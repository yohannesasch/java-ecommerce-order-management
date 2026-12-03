
package com.yohannes.ecommerce.service;

import com.yohannes.ecommerce.config.DatabaseConnectionPool;
import com.yohannes.ecommerce.domain.*;
import com.yohannes.ecommerce.repository.*;
import com.yohannes.ecommerce.repository.jdbc.*;
import com.yohannes.ecommerce.transaction.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderServiceIntegrationTest {

    private static ConnectionProvider connectionProvider;

    private static CustomerRepository customerRepository;
    private static ProductRepository productRepository;
    private static CartRepository cartRepository;
    private static OrderRepository orderRepository;

    private static JdbcTransactionManager transactionManager;

    @BeforeAll
    static void setUp() {
        DatabaseConnectionPool.initialize();

        connectionProvider = new JdbcConnectionProvider();

        customerRepository =
                new JdbcCustomerRepository(connectionProvider);

        productRepository =
                new JdbcProductRepository(connectionProvider);

        cartRepository =
                new JdbcCartRepository(connectionProvider);

        orderRepository =
                new JdbcOrderRepository(connectionProvider);

        transactionManager =
                new JdbcTransactionManager(connectionProvider);
    }

    private Customer createCustomer() {
        Customer customer = new Customer(
                generateId(),
                "Test Customer",
                UUID.randomUUID() + "@example.com",
                true
        );

        customerRepository.save(customer);
        return customer;
    }

    private Customer createInactiveCustomer() {
        Customer customer = new Customer(
                generateId(),
                "Inactive Customer",
                UUID.randomUUID() + "@example.com",
                false
        );

        customerRepository.save(customer);
        return customer;
    }

    private Product createProduct(int stock) {
        Product product = new Product(
                generateId(),
                "Test Laptop",
                "Integration test product",
                ProductCategory.ELECTRONICS,
                new BigDecimal("1000.00"),
                stock,
                true
        );

        productRepository.save(product);
        return product;
    }

    private OrderService createOrderService() {
        return new OrderService(
                orderRepository,
                productRepository,
                customerRepository,
                cartRepository,
                transactionManager
        );
    }

    private OrderService createOrderService(
            OrderRepository repository
    ) {
        return new OrderService(
                repository,
                productRepository,
                customerRepository,
                cartRepository,
                transactionManager
        );
    }

    private void addProductToCart(
            Customer customer,
            Product product,
            int quantity
    ) {
        ShoppingCart cart = new ShoppingCart(customer.getId());

        cart.addItem(product, quantity);

        cartRepository.save(cart);
    }

    private String generateId() {
        return "TEST-" + UUID.randomUUID();
    }


    private void cleanUp(
            String customerId,
            String productId,
            String orderId
    ) {
        try {
            // 1. Delete all order items belonging to this customer's orders.
            if (customerId != null) {
                try (Connection connection =
                             connectionProvider.getConnection()) {

                    try (PreparedStatement statement =
                                 connection.prepareStatement(
                                         """
                                         DELETE FROM order_items
                                         WHERE order_id IN (
                                             SELECT id FROM orders
                                             WHERE customer_id = ?
                                         )
                                         """
                                 )) {

                        statement.setString(1, customerId);
                        statement.executeUpdate();
                    }

                    // 2. Delete the customer's orders.
                    try (PreparedStatement statement =
                                 connection.prepareStatement(
                                         "DELETE FROM orders WHERE customer_id = ?"
                                 )) {

                        statement.setString(1, customerId);
                        statement.executeUpdate();
                    }
                }

                // 3. Delete the customer's shopping cart.
                cartRepository.deleteByCustomerId(customerId);
            }

            // 4. Delete the product.
            if (productId != null) {
                productRepository.deleteById(productId);
            }

            // 5. Delete the customer.
            if (customerId != null) {
                customerRepository.deleteById(customerId);
            }

        } catch (SQLException exception) {
            throw new RuntimeException(
                    "Failed to clean up integration test data",
                    exception
            );
        }
    }




    @Test
    void placeOrder_shouldCreateOrderAndReduceProductStock() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 3);

        try {
            Order order = createOrderService()
                    .placeOrder(customer.getId());

            Product updatedProduct = productRepository
                    .findById(product.getId())
                    .orElseThrow();

            assertEquals(7, updatedProduct.getStockQuantity());

            assertEquals(
                    OrderStatus.PLACED,
                    order.getStatus()
            );

            assertTrue(
                    orderRepository.existsById(order.getId())
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void placeOrder_shouldClearCartAfterSuccessfulOrder() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 2);

        try {
            createOrderService().placeOrder(customer.getId());

            ShoppingCart cart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertTrue(cart.isEmpty());

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void placeOrder_shouldPreserveProductPriceAndNameSnapshots() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 2);

        try {
            Order order = createOrderService()
                    .placeOrder(customer.getId());

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            OrderItem item = savedOrder.getItems().get(0);

            assertEquals(
                    product.getName(),
                    item.getProductName()
            );

            assertEquals(
                    new BigDecimal("1000.00"),
                    item.getUnitPrice()
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void placeOrder_shouldRejectEmptyCart() {
        Customer customer = createCustomer();

        try {
            assertThrows(
                    RuntimeException.class,
                    () -> createOrderService()
                            .placeOrder(customer.getId())
            );

        } finally {
            cleanUp(customer.getId(), null, null);
        }
    }

    @Test
    void placeOrder_shouldRejectInactiveCustomer() {
        Customer customer = createInactiveCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 1);

        try {
            assertThrows(
                    RuntimeException.class,
                    () -> createOrderService()
                            .placeOrder(customer.getId())
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void placeOrder_shouldRejectInactiveProduct() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 1);

        try {
            productRepository.save(product.withActive(false));

            assertThrows(
                    RuntimeException.class,
                    () -> createOrderService()
                            .placeOrder(customer.getId())
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void placeOrder_shouldRejectInsufficientStock() {
        Customer customer = createCustomer();
        Product product = createProduct(2);

        addProductToCart(customer, product, 5);

        try {
            assertThrows(
                    RuntimeException.class,
                    () -> createOrderService()
                            .placeOrder(customer.getId())
            );

            Product unchangedProduct = productRepository
                    .findById(product.getId())
                    .orElseThrow();

            assertEquals(2, unchangedProduct.getStockQuantity());

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void placeOrder_shouldRollbackWhenOrderPersistenceFails() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 3);

        FailingOrderRepository failingRepository =
                new FailingOrderRepository(orderRepository);

        failingRepository.setFailOnSave(true);

        try {
            assertThrows(
                    RuntimeException.class,
                    () -> createOrderService(failingRepository)
                            .placeOrder(customer.getId())
            );

            Product unchangedProduct = productRepository
                    .findById(product.getId())
                    .orElseThrow();

            ShoppingCart unchangedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertEquals(10, unchangedProduct.getStockQuantity());
            assertFalse(unchangedCart.isEmpty());

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }


    @Test
    void cancelOrder_shouldRestoreProductStock() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 3);

        try {
            Order order = createOrderService()
                    .placeOrder(customer.getId());

            createOrderService().cancelOrder(order.getId());

            Product restoredProduct = productRepository
                    .findById(product.getId())
                    .orElseThrow();

            assertEquals(10, restoredProduct.getStockQuantity());

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void cancelOrder_shouldUpdateOrderStatusToCancelled() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 2);

        try {
            Order order = createOrderService()
                    .placeOrder(customer.getId());

            createOrderService().cancelOrder(order.getId());

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(
                    OrderStatus.CANCELLED,
                    savedOrder.getStatus()
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void cancelOrder_shouldRejectAlreadyCancelledOrder() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 2);

        try {
            Order order = createOrderService()
                    .placeOrder(customer.getId());

            OrderService service = createOrderService();

            service.cancelOrder(order.getId());

            assertThrows(
                    RuntimeException.class,
                    () -> service.cancelOrder(order.getId())
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void cancelOrder_shouldRejectShippedOrder() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 2);

        try {
            OrderService service = createOrderService();

            Order order = service.placeOrder(customer.getId());

            service.confirmOrder(order.getId());
            service.shipOrder(order.getId());

            assertThrows(
                    RuntimeException.class,
                    () -> service.cancelOrder(order.getId())
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void cancelOrder_shouldRollbackWhenOrderUpdateFails() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 3);

        FailingOrderRepository failingRepository =
                new FailingOrderRepository(orderRepository);

        OrderService normalService = createOrderService();

        try {
            Order order = normalService
                    .placeOrder(customer.getId());

            Product afterPlacement = productRepository
                    .findById(product.getId())
                    .orElseThrow();

            assertEquals(7, afterPlacement.getStockQuantity());

            failingRepository.setFailOnSave(true);

            assertThrows(
                    RuntimeException.class,
                    () -> createOrderService(failingRepository)
                            .cancelOrder(order.getId())
            );

            Product unchangedProduct = productRepository
                    .findById(product.getId())
                    .orElseThrow();

            Order unchangedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(7, unchangedProduct.getStockQuantity());

            assertEquals(
                    OrderStatus.PLACED,
                    unchangedOrder.getStatus()
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }


    @Test
    void confirmOrder_shouldPersistConfirmedStatus() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 1);

        try {
            OrderService service = createOrderService();

            Order order = service.placeOrder(customer.getId());

            service.confirmOrder(order.getId());

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(
                    OrderStatus.CONFIRMED,
                    savedOrder.getStatus()
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void shipOrder_shouldPersistShippedStatus() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 1);

        try {
            OrderService service = createOrderService();

            Order order = service.placeOrder(customer.getId());

            service.confirmOrder(order.getId());
            service.shipOrder(order.getId());

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(
                    OrderStatus.SHIPPED,
                    savedOrder.getStatus()
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    @Test
    void deliverOrder_shouldPersistDeliveredStatus() {
        Customer customer = createCustomer();
        Product product = createProduct(10);

        addProductToCart(customer, product, 1);

        try {
            OrderService service = createOrderService();

            Order order = service.placeOrder(customer.getId());

            service.confirmOrder(order.getId());
            service.shipOrder(order.getId());
            service.deliverOrder(order.getId());

            Order savedOrder = orderRepository
                    .findById(order.getId())
                    .orElseThrow();

            assertEquals(
                    OrderStatus.DELIVERED,
                    savedOrder.getStatus()
            );

        } finally {
            cleanUp(customer.getId(), product.getId(), null);
        }
    }

    // ---------------------------------------------------------
    // FAILURE-INJECTING REPOSITORY
    // ---------------------------------------------------------

    private static class FailingOrderRepository
            implements OrderRepository {

        private final OrderRepository delegate;

        private boolean failOnSave;

        private FailingOrderRepository(OrderRepository delegate) {
            this.delegate = delegate;
        }

        void setFailOnSave(boolean failOnSave) {
            this.failOnSave = failOnSave;
        }

        @Override
        public void save(Order order) {
            if (failOnSave) {
                throw new RuntimeException(
                        "Simulated order persistence failure"
                );
            }

            delegate.save(order);
        }

        @Override
        public Optional<Order> findById(String id) {
            return delegate.findById(id);
        }

        @Override
        public java.util.List<Order> findAll() {
            return delegate.findAll();
        }

        @Override
        public java.util.List<Order> findByCustomerId(
                String customerId
        ) {
            return delegate.findByCustomerId(customerId);
        }

        @Override
        public boolean existsById(String id) {
            return delegate.existsById(id);
        }
    }
}
