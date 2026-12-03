
package com.yohannes.ecommerce.repository.jdbc;

import com.yohannes.ecommerce.config.DatabaseConnectionPool;
import com.yohannes.ecommerce.domain.Customer;
import com.yohannes.ecommerce.domain.Order;
import com.yohannes.ecommerce.domain.OrderItem;
import com.yohannes.ecommerce.domain.OrderStatus;
import com.yohannes.ecommerce.transaction.JdbcConnectionProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcOrderRepositoryIntegrationTest {

    private static JdbcOrderRepository orderRepository;
    private static JdbcCustomerRepository customerRepository;
    private static JdbcConnectionProvider connectionProvider;

    @BeforeAll
    static void setUp() {

        DatabaseConnectionPool.initialize();

        connectionProvider = new JdbcConnectionProvider();

        orderRepository = new JdbcOrderRepository(connectionProvider);
        customerRepository = new JdbcCustomerRepository(connectionProvider);
    }

    private Customer createCustomer() {

        String id = generateId();

        Customer customer = new Customer(
                id,
                "Order Test Customer",
                "order-" + UUID.randomUUID() + "@example.com",
                true
        );

        customerRepository.save(customer);

        return customer;
    }

    private Order createOrder(Customer customer) {

        List<OrderItem> items = List.of(
                createOrderItem("PRODUCT-001", "Laptop", "1000.00", 1),
                createOrderItem("PRODUCT-002", "Mouse", "50.00", 2)
        );

        return new Order(
                generateId(),
                customer.getId(),
                items
        );
    }

    private OrderItem createOrderItem(
            String productId,
            String productName,
            String unitPrice,
            int quantity
    ) {

        return new OrderItem(
                productId,
                productName,
                new BigDecimal(unitPrice),
                quantity
        );
    }

    private String generateId() {
        return "TEST-" + UUID.randomUUID();
    }

    private void cleanUp(String[] customerIds, String... orderIds) {

        Connection connection = connectionProvider.getConnection();

        try {

            for (String orderId : orderIds) {

                String deleteItemsSql = """
                        DELETE FROM order_items
                        WHERE order_id = ?
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(deleteItemsSql)) {

                    statement.setString(1, orderId);
                    statement.executeUpdate();
                }

                String deleteOrderSql = """
                        DELETE FROM orders
                        WHERE id = ?
                        """;

                try (PreparedStatement statement =
                             connection.prepareStatement(deleteOrderSql)) {

                    statement.setString(1, orderId);
                    statement.executeUpdate();
                }
            }

        } catch (SQLException exception) {

            throw new RuntimeException(
                    "Failed to clean up order integration test data",
                    exception
            );

        } finally {

            connectionProvider.releaseConnection(connection);
        }

        for (String customerId : customerIds) {
            customerRepository.deleteById(customerId);
        }
    }

    // --------------------------------------------------
    // SAVE TESTS
    // --------------------------------------------------

    @Test
    void save_shouldInsertNewOrder() {

        Customer customer = createCustomer();
        Order order = createOrder(customer);

        try {

            orderRepository.save(order);

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(order.getId(), savedOrder.getId());
            assertEquals(customer.getId(), savedOrder.getCustomerId());
            assertEquals(OrderStatus.PLACED, savedOrder.getStatus());
            assertEquals(2, savedOrder.getItems().size());

            assertEquals(
                    new BigDecimal("1100.00"),
                    savedOrder.getTotalAmount()
            );

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order.getId()
            );
        }
    }

    @Test
    void save_shouldUpdateExistingOrderStatus() {

        Customer customer = createCustomer();
        Order order = createOrder(customer);

        try {

            orderRepository.save(order);

            order.confirm();

            orderRepository.save(order);

            Order updatedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(
                    OrderStatus.CONFIRMED,
                    updatedOrder.getStatus()
            );

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order.getId()
            );
        }
    }

    @Test
    void save_shouldUpdateExistingOrderItems() {

        Customer customer = createCustomer();
        Order order = createOrder(customer);

        try {

            orderRepository.save(order);

            List<OrderItem> replacementItems = List.of(
                    createOrderItem(
                            "PRODUCT-003",
                            "Keyboard",
                            "75.00",
                            2
                    )
            );

            Order updatedOrder = Order.restore(
                    order.getId(),
                    customer.getId(),
                    replacementItems,
                    order.getCreatedAt(),
                    order.getStatus()
            );

            orderRepository.save(updatedOrder);

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(1, savedOrder.getItems().size());

            assertEquals(
                    "PRODUCT-003",
                    savedOrder.getItems().get(0).getProductId()
            );

            assertEquals(
                    new BigDecimal("150.00"),
                    savedOrder.getTotalAmount()
            );

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order.getId()
            );
        }
    }


    @Test
    void save_shouldPreserveOrderCreatedAtWhenUpdating() {

        Customer customer = createCustomer();

        Order generatedOrder = createOrder(customer);

        // Match MySQL DATETIME(6) precision before persistence.
        Instant expectedCreatedAt = generatedOrder.getCreatedAt()
                .truncatedTo(ChronoUnit.MICROS);

        Order order = Order.restore(
                generatedOrder.getId(),
                generatedOrder.getCustomerId(),
                generatedOrder.getItems(),
                expectedCreatedAt,
                generatedOrder.getStatus()
        );

        try {

            orderRepository.save(order);

            order.confirm();

            orderRepository.save(order);

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(
                    expectedCreatedAt,
                    savedOrder.getCreatedAt()
            );

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order.getId()
            );
        }
    }

    @Test
    void save_shouldNotDuplicateOrderItemsWhenUpdating() {

        Customer customer = createCustomer();
        Order order = createOrder(customer);

        try {

            orderRepository.save(order);

            order.confirm();

            orderRepository.save(order);

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(2, savedOrder.getItems().size());

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order.getId()
            );
        }
    }

    // --------------------------------------------------
    // FIND BY ID TESTS
    // --------------------------------------------------

    @Test
    void findById_shouldReturnOrderWhenExists() {

        Customer customer = createCustomer();
        Order order = createOrder(customer);

        try {

            orderRepository.save(order);

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(order.getId(), savedOrder.getId());
            assertEquals(customer.getId(), savedOrder.getCustomerId());
            assertEquals(2, savedOrder.getItems().size());

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order.getId()
            );
        }
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {

        String orderId = generateId();

        assertTrue(orderRepository.findById(orderId).isEmpty());
    }

    // --------------------------------------------------
    // FIND ALL TESTS
    // --------------------------------------------------

    @Test
    void findAll_shouldReturnAllOrders() {

        Customer customer1 = createCustomer();
        Customer customer2 = createCustomer();

        Order order1 = createOrder(customer1);
        Order order2 = createOrder(customer2);

        try {

            orderRepository.save(order1);
            orderRepository.save(order2);

            List<Order> orders = orderRepository.findAll();

            assertTrue(
                    orders.stream().anyMatch(
                            order -> order.getId().equals(order1.getId())
                    )
            );

            assertTrue(
                    orders.stream().anyMatch(
                            order -> order.getId().equals(order2.getId())
                    )
            );

        } finally {

            cleanUp(
                    new String[]{customer1.getId(), customer2.getId()},
                    order1.getId(),
                    order2.getId()
            );
        }
    }

    @Test
    void findAll_shouldGroupOrderItemsCorrectly() {

        Customer customer = createCustomer();

        Order order1 = createOrder(customer);

        Order order2 = new Order(
                generateId(),
                customer.getId(),
                List.of(
                        createOrderItem(
                                "PRODUCT-003",
                                "Keyboard",
                                "75.00",
                                1
                        )
                )
        );

        try {

            orderRepository.save(order1);
            orderRepository.save(order2);

            List<Order> orders = orderRepository.findAll();

            Order savedOrder1 = orders.stream()
                    .filter(order -> order.getId().equals(order1.getId()))
                    .findFirst()
                    .orElseThrow();

            Order savedOrder2 = orders.stream()
                    .filter(order -> order.getId().equals(order2.getId()))
                    .findFirst()
                    .orElseThrow();

            assertEquals(2, savedOrder1.getItems().size());
            assertEquals(1, savedOrder2.getItems().size());

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order1.getId(),
                    order2.getId()
            );
        }
    }

    @Test
    void findAll_shouldReturnNewestOrdersFirst() {

        Customer customer = createCustomer();

        Instant olderTime = Instant.parse("2026-01-01T10:00:00Z");
        Instant newerTime = Instant.parse("2026-02-01T10:00:00Z");

        Order olderOrder = Order.restore(
                generateId(),
                customer.getId(),
                List.of(createOrderItem(
                        "PRODUCT-001", "Laptop", "1000.00", 1
                )),
                olderTime,
                OrderStatus.PLACED
        );

        Order newerOrder = Order.restore(
                generateId(),
                customer.getId(),
                List.of(createOrderItem(
                        "PRODUCT-002", "Mouse", "50.00", 1
                )),
                newerTime,
                OrderStatus.PLACED
        );

        try {

            orderRepository.save(olderOrder);
            orderRepository.save(newerOrder);

            List<Order> orders = orderRepository.findAll();

            int olderIndex = -1;
            int newerIndex = -1;

            for (int i = 0; i < orders.size(); i++) {

                if (orders.get(i).getId().equals(olderOrder.getId())) {
                    olderIndex = i;
                }

                if (orders.get(i).getId().equals(newerOrder.getId())) {
                    newerIndex = i;
                }
            }

            assertTrue(olderIndex >= 0);
            assertTrue(newerIndex >= 0);
            assertTrue(newerIndex < olderIndex);

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    olderOrder.getId(),
                    newerOrder.getId()
            );
        }
    }

    // --------------------------------------------------
    // FIND BY CUSTOMER ID TESTS
    // --------------------------------------------------

    @Test
    void findByCustomerId_shouldReturnCustomerOrders() {

        Customer customer = createCustomer();

        Order order1 = createOrder(customer);
        Order order2 = createOrder(customer);

        try {

            orderRepository.save(order1);
            orderRepository.save(order2);

            List<Order> orders = orderRepository
                    .findByCustomerId(customer.getId());

            assertEquals(2, orders.size());

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order1.getId(),
                    order2.getId()
            );
        }
    }

    @Test
    void findByCustomerId_shouldReturnEmptyListWhenNoOrdersExist() {

        Customer customer = createCustomer();

        try {

            List<Order> orders = orderRepository
                    .findByCustomerId(customer.getId());

            assertTrue(orders.isEmpty());

        } finally {

            cleanUp(
                    new String[]{customer.getId()}
            );
        }
    }

    @Test
    void findByCustomerId_shouldNotReturnOtherCustomersOrders() {

        Customer customer1 = createCustomer();
        Customer customer2 = createCustomer();

        Order order1 = createOrder(customer1);
        Order order2 = createOrder(customer2);

        try {

            orderRepository.save(order1);
            orderRepository.save(order2);

            List<Order> customer1Orders = orderRepository
                    .findByCustomerId(customer1.getId());

            assertEquals(1, customer1Orders.size());

            assertEquals(
                    order1.getId(),
                    customer1Orders.get(0).getId()
            );

        } finally {

            cleanUp(
                    new String[]{customer1.getId(), customer2.getId()},
                    order1.getId(),
                    order2.getId()
            );
        }
    }

    // --------------------------------------------------
    // EXISTS BY ID TESTS
    // --------------------------------------------------

    @Test
    void existsById_shouldReturnTrueWhenOrderExists() {

        Customer customer = createCustomer();
        Order order = createOrder(customer);

        try {

            orderRepository.save(order);

            assertTrue(orderRepository.existsById(order.getId()));

        } finally {

            cleanUp(
                    new String[]{customer.getId()},
                    order.getId()
            );
        }
    }

    @Test
    void existsById_shouldReturnFalseWhenOrderDoesNotExist() {

        String orderId = generateId();

        assertFalse(orderRepository.existsById(orderId));
    }
}
