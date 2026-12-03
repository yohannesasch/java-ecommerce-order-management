package com.yohannes.ecommerce.repository.jdbc;

import com.yohannes.ecommerce.domain.Customer;
import com.yohannes.ecommerce.exception.DatabaseException;
import com.yohannes.ecommerce.repository.CustomerRepository;
import com.yohannes.ecommerce.transaction.ConnectionProvider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class JdbcCustomerRepository implements CustomerRepository {

    private final ConnectionProvider connectionProvider;

    public JdbcCustomerRepository(ConnectionProvider connectionProvider) {
        this.connectionProvider = Objects.requireNonNull(

                connectionProvider,
                "Connection provider cannot be null"
        );
    }


    private Customer mapRow(ResultSet resultSet) throws SQLException {

        String id = resultSet.getString("id");
        String name = resultSet.getString("name");
        String email = resultSet.getString("email");
        boolean active = resultSet.getBoolean("active");

        LocalDateTime registeredAt = resultSet.getObject(
                "registered_at",
                LocalDateTime.class
        );

        Instant registeredAtInstant = registeredAt.toInstant(ZoneOffset.UTC);

        return new Customer(
                id,
                name,
                email,
                active,
                registeredAtInstant
        );
    }


    @Override
    public void save(Customer customer) {
        Objects.requireNonNull(customer, "Customer cannot be null");

        String updateSql = """
                UPDATE customers
                SET name = ?,
                    email= ?,
                    active = ?,
                    registered_at = ?
                WHERE id = ?
                """;

        String insertSql = """
                INSERT INTO customers (id, name, email, active, registered_at)
                VALUES (?, ?, ?, ?, ?)
                """;

        Connection connection = connectionProvider.getConnection();

        try {
            LocalDateTime registeredAt = LocalDateTime.ofInstant(
                    customer.getRegisteredAt(),
                    ZoneOffset.UTC
            );

            int updateRows;

            try (PreparedStatement updateStatement = connection.prepareStatement(updateSql)) {

                updateStatement.setString(1, customer.getName());
                updateStatement.setString(2, customer.getEmail());
                updateStatement.setBoolean(3, customer.isActive());
                updateStatement.setObject(4, registeredAt);
                updateStatement.setString(5, customer.getId());

                updateRows = updateStatement.executeUpdate();
            }

            if (updateRows == 0 && !customerExists(connection,customer.getId())) {

                try (PreparedStatement insertStatement =
                        connection.prepareStatement(insertSql)) {

                    insertStatement.setString(1, customer.getId());
                    insertStatement.setString(2, customer.getName());
                    insertStatement.setString(3, customer.getEmail());
                    insertStatement.setBoolean(4, customer.isActive());
                    insertStatement.setObject(5, registeredAt);

                    insertStatement.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save customer.", e);
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    private boolean customerExists(Connection connection, String id) {

        String sql = """
                SELECT EXISTS(
                    SELECT 1
                    FROM customers
                    WHERE id = ?
                )
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                return resultSet.next() && resultSet.getBoolean(1);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check customer existence", e);
        }
    }


    @Override
    public Optional<Customer> findById(String id) {
        Objects.requireNonNull(id, "Customer ID cannot be null");

        String sql = """
            SELECT id, name, email, active, registered_at
            FROM customers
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

        } catch (SQLException e) {
            throw new DatabaseException("Failed to find customer by ID.", e);
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public Optional<Customer> findByEmail(String email) {
        Objects.requireNonNull(email, "Customer email cannot be null");

        String sql = """
            SELECT id, name, email, active, registered_at
            FROM customers
            WHERE email = ?
            """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapRow(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new DatabaseException("Failed to find customer by email.", e);
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public List<Customer> findAll() {

        String sql = """
            SELECT id, name, email, active, registered_at
            FROM customers
            """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            List<Customer> customers = new ArrayList<>();

            while (resultSet.next()) {
                customers.add(mapRow(resultSet));
            }

            return List.copyOf(customers);

        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve all customers.", e);
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public boolean existsById(String id) {
        Objects.requireNonNull(id, "Customer ID cannot be null");

        String sql = """
            SELECT EXISTS (
                SELECT 1
                FROM customers
                WHERE id = ?
            )
            """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                resultSet.next();

                return resultSet.getBoolean(1);
            }

        } catch (SQLException e) {
            throw new DatabaseException("Failed to check customer existence.", e);
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }

    @Override
    public void deleteById(String id) {
        Objects.requireNonNull(id, "Customer ID cannot be null");

        String sql = """
            DELETE FROM customers
            WHERE id = ?
            """;

        Connection connection = connectionProvider.getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, id);

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete customer.", e);
        } finally {
            connectionProvider.releaseConnection(connection);
        }
    }


}
