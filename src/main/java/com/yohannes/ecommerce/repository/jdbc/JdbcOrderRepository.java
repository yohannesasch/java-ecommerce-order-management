package com.yohannes.ecommerce.repository.jdbc;

import com.yohannes.ecommerce.domain.Order;
import com.yohannes.ecommerce.domain.OrderItem;
import com.yohannes.ecommerce.domain.OrderStatus;
import com.yohannes.ecommerce.exception.DatabaseException;
import com.yohannes.ecommerce.repository.OrderRepository;
import com.yohannes.ecommerce.transaction.ConnectionProvider;

import java.sql.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class JdbcOrderRepository implements OrderRepository {

    private final ConnectionProvider connectionProvider;

    public JdbcOrderRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(
                connectionProvider,
                "Connection provide cannot be null"
        );
    }



    @Override
    public void save(Order order) {

        Objects.requireNonNull(order, "Order cannot be null");

        String insertOrderSql = """
            INSERT INTO orders (
                id,
                customer_id,
                created_at,
                total_amount,
                status
            )
            VALUES (?, ?, ?, ?, ?)
            """;

        String updateOrderSql = """
            UPDATE orders
            SET customer_id = ?,
                created_at = ?,
                total_amount = ?,
                status = ?
            WHERE id = ?
            """;

        String deleteOrderItemsSql = """
            DELETE FROM order_items
            WHERE order_id = ?
            """;

        String insertOrderItemSql = """
            INSERT INTO order_items (
                order_id,
                product_id,
                product_name,
                unit_price,
                quantity
            )
            VALUES (?, ?, ?, ?, ?)
            """;

        Connection connection = connectionProvider.getConnection();

        try {

            LocalDateTime createdAt = LocalDateTime.ofInstant(
                    order.getCreatedAt(),
                    ZoneOffset.UTC
            );

            int updatedRows;

            try (PreparedStatement statement =
                         connection.prepareStatement(updateOrderSql)) {

                statement.setString(1, order.getCustomerId());
                statement.setTimestamp(2, Timestamp.valueOf(createdAt));
                statement.setBigDecimal(3, order.getTotalAmount());
                statement.setString(4, order.getStatus().name());
                statement.setString(5, order.getId());

                updatedRows = statement.executeUpdate();
            }

            boolean isNewOrder =
                    updatedRows == 0 && !existsById(connection, order.getId());

            if (isNewOrder) {

                try (PreparedStatement statement =
                             connection.prepareStatement(insertOrderSql)) {

                    statement.setString(1, order.getId());
                    statement.setString(2, order.getCustomerId());
                    statement.setTimestamp(3, Timestamp.valueOf(createdAt));
                    statement.setBigDecimal(4, order.getTotalAmount());
                    statement.setString(5, order.getStatus().name());

                    statement.executeUpdate();
                }

            } else {

                try (PreparedStatement statement =
                             connection.prepareStatement(deleteOrderItemsSql)) {

                    statement.setString(1, order.getId());
                    statement.executeUpdate();
                }
            }

            try (PreparedStatement statement =
                         connection.prepareStatement(insertOrderItemSql)) {

                for (OrderItem item : order.getItems()) {

                    statement.setString(1, order.getId());
                    statement.setString(2, item.getProductId());
                    statement.setString(3, item.getProductName());
                    statement.setBigDecimal(4, item.getUnitPrice());
                    statement.setInt(5, item.getQuantity());

                    statement.addBatch();
                }

                statement.executeBatch();
            }

        } catch (SQLException exception) {

            throw new DatabaseException(
                    "Failed to save order: " + order.getId(),
                    exception
            );

        } finally {

            connectionProvider.releaseConnection(connection);
        }
    }

    private boolean existsById(Connection connection, String id) {
        String sql = """
            SELECT EXISTS(
                SELECT 1
                FROM orders
                WHERE id = ?
            )
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() && resultSet.getBoolean(1);
            }
        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to check order existence: " + id,
                    exception
            );
        }
    }



    @Override
    public Optional<Order> findById(String id) {
        Objects.requireNonNull(id, "Order ID cannot be null");

        String sql = """
            SELECT
                o.id AS order_id,
                o.customer_id,
                o.created_at,
                o.total_amount,
                o.status,
                oi.product_id,
                oi.product_name,
                oi.unit_price,
                oi.quantity
            FROM orders o
            JOIN order_items oi
                ON o.id = oi.order_id
            WHERE o.id = ?
            """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    return Optional.empty();
                }

                String orderId = resultSet.getString("order_id");
                String customerId = resultSet.getString("customer_id");

                LocalDateTime createdAt = resultSet
                        .getTimestamp("created_at")
                        .toLocalDateTime();

                Instant createdAtInstant = createdAt.toInstant(
                        ZoneOffset.UTC
                );

                OrderStatus status = OrderStatus.valueOf(
                        resultSet.getString("status")
                );

                List<OrderItem> items = new ArrayList<>();

                do {
                    OrderItem item = new OrderItem(
                            resultSet.getString("product_id"),
                            resultSet.getString("product_name"),
                            resultSet.getBigDecimal("unit_price"),
                            resultSet.getInt("quantity")
                    );

                    items.add(item);

                } while (resultSet.next());

                Order order = Order.restore(
                        orderId,
                        customerId,
                        items,
                        createdAtInstant,
                        status
                );

                return Optional.of(order);
            }

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to find order: " + id,
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }


    @Override
    public List<Order> findAll() {

        String sql = """
                SELECT 
                    o.id AS order_id,
                    o.customer_id,
                    o.created_at,
                    o.total_amount,
                    o.status,
                    oi.product_id,
                    oi.product_name,
                    oi.unit_price,
                    oi.quantity
                FROM orders o 
                JOIN order_items oi 
                    ON o.id = oi.order_id
                ORDER BY o.created_at DESC, o.id
                """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement =
                connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            List<Order> orders = new ArrayList<>();

            String currentOrderId = null;
            String currentCustomerId = null;
            Instant currentCreatedAt = null;
            OrderStatus currentStatus = null;

            List<OrderItem> currentItems = new ArrayList<>();

            while (resultSet.next()) {

                String orderId = resultSet.getString("order_id");

                if (currentOrderId != null && !currentOrderId.equals(orderId)) {

                    orders.add(Order.restore(
                            currentOrderId,
                            currentCustomerId,
                            currentItems,
                            currentCreatedAt,
                            currentStatus
                    ));

                    currentItems = new ArrayList<>();
                }

                if (!orderId.equals(currentOrderId)) {

                    currentOrderId = orderId;

                    currentCustomerId = resultSet.getString("customer_id");

                    LocalDateTime createdAt = resultSet
                            .getTimestamp("created_at")
                            .toLocalDateTime();

                    currentCreatedAt = createdAt.toInstant(
                            ZoneOffset.UTC
                    );

                    currentStatus = OrderStatus.valueOf(
                            resultSet.getString("status")
                    );
                }

                OrderItem item = new OrderItem(
                        resultSet.getString("product_id"),
                        resultSet.getString("product_name"),
                        resultSet.getBigDecimal("unit_price"),
                        resultSet.getInt("quantity")
                );

                currentItems.add(item);
            }

            if (currentOrderId != null) {

                orders.add(Order.restore(
                        currentOrderId,
                        currentCustomerId,
                        currentItems,
                        currentCreatedAt,
                        currentStatus
                ));
            }

            return List.copyOf(orders);

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to retrieve all orders.",
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public List<Order> findByCustomerId(String customerId) {
        Objects.requireNonNull(customerId, "Customer ID cannot be null");

        String sql = """
                SELECT
                    o.id AS order_id,
                    o.customer_id,
                    o.created_at,
                    o.total_amount,
                    o.status,
                    oi.product_id,
                    oi.product_name,
                    oi.unit_price,
                    oi.quantity
                FROM orders o
                JOIN order_items oi
                    ON o.id = oi.order_id
                WHERE o.customer_id = ?
                ORDER BY o.created_at DESC, o.id
                """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customerId);

            try (ResultSet resultSet = statement.executeQuery()) {

                List<Order> orders = new ArrayList<>();

                String currentOrderId = null;
                String currentCustomerId = null;
                Instant currentCreatedAt = null;
                OrderStatus currentStatus = null;
                List<OrderItem> currentItems = new ArrayList<>();

                while (resultSet.next()) {

                    String orderId = resultSet.getString("order_id");

                    if (currentOrderId != null && !currentOrderId.equals(orderId)) {

                        orders.add(Order.restore(
                                currentOrderId,
                                currentCustomerId,
                                currentItems,
                                currentCreatedAt,
                                currentStatus
                        ));

                        currentItems = new ArrayList<>();
                    }

                    if (!orderId.equals(currentOrderId)) {

                        currentOrderId = orderId;

                        currentCustomerId = resultSet.getString("customer_id");

                        LocalDateTime createdAt = resultSet
                                .getTimestamp("created_at")
                                .toLocalDateTime();

                        currentCreatedAt = createdAt.toInstant(
                                ZoneOffset.UTC
                        );

                        currentStatus = OrderStatus.valueOf(
                                resultSet.getString("status")
                        );
                    }

                    OrderItem item = new OrderItem(
                            resultSet.getString("product_id"),
                            resultSet.getString("product_name"),
                            resultSet.getBigDecimal("unit_price"),
                            resultSet.getInt("quantity")
                    );

                    currentItems.add(item);
                }

                if (currentOrderId != null) {
                    orders.add(Order.restore(
                            currentOrderId,
                            currentCustomerId,
                            currentItems,
                            currentCreatedAt,
                            currentStatus
                    ));
                }

                return List.copyOf(orders);
            }
        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to retrieve orders for customer: " + customerId,
                    exception
            );
        }
    }

    @Override
    public boolean existsById(String id) {
        Objects.requireNonNull(id, "Order ID cannot be null");

        String sql = """
                SELECT EXISTS(
                    SELECT 1
                    FROM orders
                    WHERE id = ?
                )
                """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                return resultSet.next() && resultSet.getBoolean(1);
            }
        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to check order existence: " + id,
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }


}
