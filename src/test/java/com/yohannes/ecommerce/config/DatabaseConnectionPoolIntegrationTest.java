package com.yohannes.ecommerce.config;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

public class DatabaseConnectionPoolIntegrationTest {

    @BeforeEach
    void setUp() {
        DatabaseConnectionPool.initialize();
    }

    @AfterAll
    static void tearDown() {
        DatabaseConnectionPool.shutdown();
    }

    @Test
    void shouldCannectToDatabaseSuccessfully() throws Exception {

        try (Connection connection =
                DatabaseConnectionPool.getConnection()) {

            assertNotNull(connection);
            assertFalse(connection.isClosed());

            assertEquals("ecommerce_db", connection.getCatalog());
        }
    }

    @Test
    void shouldExecuteSqlQuerySuccessfully() throws Exception {

        try (Connection connection = DatabaseConnectionPool.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT 1")) {

            assertTrue(resultSet.next());
            assertEquals(1, resultSet.getInt(1));
        }
    }

    @Test
    void shouldProvideMultipleConnections() throws Exception {
        try (Connection first =
                DatabaseConnectionPool.getConnection();
        Connection second =
                DatabaseConnectionPool.getConnection()) {

            assertNotNull(first);
            assertNotNull(second);

            assertNotSame(first, second);

            assertTrue(first.isValid(2));
        }
    }


    @Test
    void shouldUseUtcSessionTimezone() throws Exception {
        String sql = """
            SELECT
                @@session.time_zone,
                NOW(6),
                UTC_TIMESTAMP(6)
            """;

        try (Connection connection = DatabaseConnectionPool.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {

            assertTrue(resultSet.next());
            String sessionTimeZone = resultSet.getString(1);
            String nowUtc = resultSet.getString(2);
            String utcTimestamp = resultSet.getString(3);

            System.out.println("Session timezone: " + sessionTimeZone);
            System.out.println("NOW(): " + nowUtc);
            System.out.println("UTC_TIMESTAMP(): " + utcTimestamp);

            assertEquals("+00:00", sessionTimeZone);
        }
    }
}
