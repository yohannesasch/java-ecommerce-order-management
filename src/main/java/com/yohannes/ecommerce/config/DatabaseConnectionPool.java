package com.yohannes.ecommerce.config;

import com.yohannes.ecommerce.exception.DatabaseConfigurationException;
import com.yohannes.ecommerce.exception.DatabaseException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnectionPool {

    private static volatile HikariDataSource dataSource;

    private DatabaseConnectionPool() {}

    public static synchronized void initialize() {

        if (dataSource != null && !dataSource.isClosed()) {
            return;
        }

        String url = requireEnvironmentVariable("DB_URL");
        String username = requireEnvironmentVariable("DB_USERNAME");
        String password = requireEnvironmentVariable("DB_PASSWORD");

        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);

        config.setPoolName("ecommerceConnectionPool");

        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);

        config.setConnectionTimeout(30_000);
        config.setIdleTimeout(600_000);

        config.setMaxLifetime(1_800_000);

        config.setAutoCommit(true);

        try {
            dataSource = new HikariDataSource(config);
        } catch (RuntimeException exception) {
            throw new DatabaseException(
                    "Failed to initialize the database connection pool.",
                    exception
            );
        }
    }

    public static Connection getConnection() throws SQLException {

        HikariDataSource currentDataSource = dataSource;

        if (currentDataSource == null || currentDataSource.isClosed())  {
            throw new DatabaseException(
                    "Database connection pool has not been initialized."
            );
        }


        try {
            return currentDataSource.getConnection();
        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to obtain a database connection.",
                    exception
            );
        }
    }

    public static synchronized void shutdown() {

        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
        }
    }




    private static String requireEnvironmentVariable(String name) {

        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            throw new DatabaseConfigurationException(
                    "Required environmental variable is missing: " + name
            );
        }

        return value;
    }
}
