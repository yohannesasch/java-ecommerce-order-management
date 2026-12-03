package com.yohannes.ecommerce.repository.jdbc;

import com.yohannes.ecommerce.domain.CartItem;
import com.yohannes.ecommerce.domain.Product;
import com.yohannes.ecommerce.domain.ProductCategory;
import com.yohannes.ecommerce.domain.ShoppingCart;
import com.yohannes.ecommerce.exception.DatabaseException;
import com.yohannes.ecommerce.repository.CartRepository;
import com.yohannes.ecommerce.transaction.ConnectionProvider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

public class JdbcCartRepository implements CartRepository {

    private final ConnectionProvider connectionProvider;

    public JdbcCartRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(
                connectionProvider,
                "Connection provider cannot be null"
        );
    }

    @Override
    public void save(ShoppingCart cart) {
        Objects.requireNonNull(cart, "Cart cannot be null");

        String insertCartSql = """
            INSERT INTO shopping_carts (customer_id)
            VALUES (?)
            ON DUPLICATE KEY UPDATE customer_id = customer_id
            """;

        String deleteItemsSql = """
            DELETE FROM cart_items
            WHERE customer_id = ?
            """;

        String insertItemSql = """
            INSERT INTO cart_items (
                customer_id,
                product_id,
                quantity
            )
            VALUES (?, ?, ?)
            """;

        Connection connection = connectionProvider.getConnection();

        try {
            // Ensure the cart exists.
            try (PreparedStatement statement =
                         connection.prepareStatement(insertCartSql)) {

                statement.setString(1, cart.getCustomerId());
                statement.executeUpdate();
            }

            // Remove existing cart items.
            try (PreparedStatement statement =
                         connection.prepareStatement(deleteItemsSql)) {

                statement.setString(1, cart.getCustomerId());
                statement.executeUpdate();
            }

            // Insert the current cart items.
            try (PreparedStatement statement =
                         connection.prepareStatement(insertItemSql)) {

                for (CartItem item : cart.getItems()) {

                    statement.setString(1, cart.getCustomerId());
                    statement.setString(2, item.getProduct().getId());
                    statement.setInt(3, item.getQuantity());

                    statement.addBatch();
                }

                statement.executeBatch();
            }

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to save shopping cart.",
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }



    @Override
    public Optional<ShoppingCart> findByCustomerId(String customerId) {
        Objects.requireNonNull(customerId, "Customer ID cannot be null");

        String sql = """
                SELECT 
                    c.customer_id,
                    p.id AS product_id,
                    p.name,
                    p.description,
                    p.category,
                    p.price,
                    p.stock_quantity,
                    p.active,
                    ci.quantity
                FROM shopping_carts c
                LEFT JOIN cart_items ci
                    ON c.customer_id = ci.customer_id
                LEFT JOIN products p 
                    ON ci.product_id = p.id
                WHERE c.customer_id = ?
                """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement =
                connection.prepareStatement(sql)) {

            statement.setString(1, customerId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (!resultSet.next()) {
                    return Optional.empty();
                }

                ShoppingCart cart = new ShoppingCart(
                        resultSet.getString("customer_id")
                );

                do {
                    String productId = resultSet.getString("product_id");

                    if (productId != null) {

                        Product product = new Product(
                                productId,
                                resultSet.getString("name"),
                                resultSet.getString("description"),
                                ProductCategory.valueOf(resultSet.getString("category")),
                                resultSet.getBigDecimal("price"),
                                resultSet.getInt("stock_quantity"),
                                resultSet.getBoolean("active")
                        );

                        int quantity = resultSet.getInt("quantity");

                        cart.addItem(product, quantity);
                    }
                } while (resultSet.next());

                return Optional.of(cart);
            }
        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to find shopping cart for customer: " + customerId,
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public boolean existsByCustomerId(String customerId) {
        Objects.requireNonNull(customerId, "Customer ID cannot be null");

        String sql = """
                SELECT EXISTS(
                    SELECT 1
                    FROM shopping_carts
                    WHERE customer_id = ?
                )
                """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customerId);

            try (ResultSet resultSet = statement.executeQuery()) {

                return resultSet.next() && resultSet.getBoolean(1);
            }
        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to check shopping cart existence.",
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public void deleteByCustomerId(String customerId) {
        Objects.requireNonNull(customerId, "Customer ID cannot be null");

        String sql = """
                DELETE FROM shopping_carts
                WHERE customer_id = ?
                """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customerId);
            statement.executeUpdate();

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to delete shopping cart fro customer: " + customerId,
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

}
