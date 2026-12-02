package com.yohannes.ecommerce.transaction;

import com.yohannes.ecommerce.config.DatabaseConnectionPool;
import com.yohannes.ecommerce.exception.DatabaseException;

import java.sql.Connection;
import java.sql.SQLException;

public class JdbcConnectionProvider implements ConnectionProvider {

    @Override
    public Connection getConnection() {

        Connection transactionConnection =
                TransactionContext.getCurrentConnection();

        if (transactionConnection != null) {
            return transactionConnection;
        }

        try {
            return DatabaseConnectionPool.getConnection();

        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to get database connection",
                    exception
            );
        }
    }

    @Override
    public void releaseConnection(Connection connection) {

        if (connection == null) {
            return;
        }

        Connection transactionConnection =
                TransactionContext.getCurrentConnection();

        if (connection == transactionConnection) {
            return;
        }

        try {
            connection.close();
        } catch (SQLException exception) {
            throw new DatabaseException(
                    "Failed to release database connection.",
                    exception
            );
        }
    }
}