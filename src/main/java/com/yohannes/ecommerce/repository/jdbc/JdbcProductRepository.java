package com.yohannes.ecommerce.repository.jdbc;

import com.yohannes.ecommerce.domain.Product;
import com.yohannes.ecommerce.domain.ProductCategory;
import com.yohannes.ecommerce.exception.DatabaseException;
import com.yohannes.ecommerce.repository.ProductRepository;
import com.yohannes.ecommerce.transaction.ConnectionProvider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

public class JdbcProductRepository implements ProductRepository {

    private final ConnectionProvider connectionProvider;

    public JdbcProductRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(
                connectionProvider,
                "Connection provider cannot be null"
        );
    }

    //helper method
    private Product mapRow(ResultSet resultSet) throws SQLException {

        return new Product(
                resultSet.getString("id"),
                resultSet.getString("name"),
                resultSet.getString("description"),
                ProductCategory.valueOf(resultSet.getString("category")),
                resultSet.getBigDecimal("price"),
                resultSet.getInt("stock_quantity"),
                resultSet.getBoolean("active")
        );
    }



    @Override
    public void save(Product product) {
        Objects.requireNonNull(product, "Product cannot be null");

        String updateSql = """
            UPDATE products
            SET name = ?,
                description = ?,
                category = ?,
                price = ?,
                stock_quantity = ?,
                active = ?
            WHERE id = ?
            """;

        String insertSql = """
            INSERT INTO products (
                id,
                name,
                description,
                category,
                price,
                stock_quantity,
                active
            )
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        Connection connection = connectionProvider.getConnection();

        try {
            int updateRows;

            try (PreparedStatement updateStatement =
                         connection.prepareStatement(updateSql)) {

                updateStatement.setString(1, product.getName());
                updateStatement.setString(2, product.getDescription());
                updateStatement.setString(3, product.getCategory().name());
                updateStatement.setBigDecimal(4, product.getPrice());
                updateStatement.setInt(5, product.getStockQuantity());
                updateStatement.setBoolean(6, product.isActive());
                updateStatement.setString(7, product.getId());

                updateRows = updateStatement.executeUpdate();
            }

            if (updateRows == 0 && !existsById(connection, product.getId())) {

                try (PreparedStatement insertStatement =
                             connection.prepareStatement(insertSql)) {

                    insertStatement.setString(1, product.getId());
                    insertStatement.setString(2, product.getName());
                    insertStatement.setString(3, product.getDescription());
                    insertStatement.setString(4, product.getCategory().name());
                    insertStatement.setBigDecimal(5, product.getPrice());
                    insertStatement.setInt(6, product.getStockQuantity());
                    insertStatement.setBoolean(7, product.isActive());

                    insertStatement.executeUpdate();
                }
            }

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to save product.",
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    // helper method
    private boolean existsById(Connection connection, String id) {
        String sql = """
            SELECT EXISTS(
                SELECT 1
                FROM products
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
                    "Failed to check product existence.",
                    exception
            );
        }
    }


    @Override
    public Optional<Product> findById(String id) {
        Objects.requireNonNull(id, "Product ID cannot be null");

        String sql = """
            SELECT id,
                   name,
                   description,
                   category,
                   price,
                   stock_quantity,
                   active
            FROM products
            WHERE id = ?
            """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapRow(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to find product by ID.",
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public List<Product> findAll() {

        String sql = """
            SELECT id,
                   name,
                   description,
                   category,
                   price,
                   stock_quantity,
                   active
            FROM products
            """;

        List<Product> products = new ArrayList<>();

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                products.add(mapRow(resultSet));
            }

            return List.copyOf(products);

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to retrieve all products.",
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public boolean existsById(String id) {
        Objects.requireNonNull(id, "Product ID cannot be null");

        String sql = """
            SELECT EXISTS(
                SELECT 1
                FROM products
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
                    "Failed to check product existence.",
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public void deleteById(String id) {
        Objects.requireNonNull(id, "Product ID cannot be null");

        String sql = """
            DELETE FROM products
            WHERE id = ?
            """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, id);

            statement.executeUpdate();

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to delete product.",
                    exception
            );
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }
}
