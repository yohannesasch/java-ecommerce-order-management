package com.yohannes.ecommerce.transaction;

import com.yohannes.ecommerce.exception.DatabaseException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.function.Supplier;

public class JdbcTransactionManager implements TransactionManager{

    private final ConnectionProvider connectionProvider;

    public JdbcTransactionManager(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public <T> T executeInTransaction(Supplier<T> operation) {

        Connection existingConnection =
                TransactionContext.getCurrentConnection();

        if (existingConnection != null) {
            return executeNestedTransaction(operation);
        }

        Connection connection = connectionProvider.getConnection();

        Throwable transactionFailure = null;

        try {
            connection.setAutoCommit(false);

            TransactionContext.setCurrentConnection(connection);

            T result = operation.get();

            if (TransactionContext.isRollbackOnly()) {
                throw new DatabaseException(
                        "Transaction was marked as rollback-only"
                );
            }

            connection.commit();

            return result;

        } catch (Exception | Error exception) {

            rollback(connection, exception);

            if (exception instanceof RuntimeException runtimeException) {
                transactionFailure = runtimeException;
                throw runtimeException;
            }

            if (exception instanceof Error error) {
                transactionFailure = error;
                throw error;
            }

            DatabaseException databaseException =
                    new DatabaseException(
                            "Transaction execution failed.",
                            exception
                    );

            transactionFailure = databaseException;

            throw databaseException;

        } finally {

            TransactionContext.clear();

            try {
                connectionProvider.releaseConnection(connection);
            } catch (RuntimeException cleanupException) {

                if (transactionFailure != null) {
                    transactionFailure.addSuppressed(cleanupException);
                } else {
                    throw cleanupException;
                }
            }
        }
    }

    @Override
    public void executeInTransaction(Runnable operation) {

        executeInTransaction(() -> {
            operation.run();
            return null;
        });
    }


    private <T> T executeNestedTransaction(Supplier<T> operation) {

        try {
            return operation.get();
        } catch (RuntimeException | Error exception) {

            TransactionContext.setRollbackOnly();

            throw exception;
        }
    }

    private void rollback(Connection connection, Throwable originalException) {

        try {
            connection.rollback();
        } catch (SQLException rollbackException) {

            originalException.addSuppressed(rollbackException);
        }
    }
}
