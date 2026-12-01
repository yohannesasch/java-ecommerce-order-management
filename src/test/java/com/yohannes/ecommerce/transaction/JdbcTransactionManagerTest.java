package com.yohannes.ecommerce.transaction;

import com.yohannes.ecommerce.exception.DatabaseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JdbcTransactionManagerTest {

    private ConnectionProvider connectionProvider;
    private Connection connection;
    private JdbcTransactionManager transactionManager;


    @BeforeEach
    void setUp() {

        connectionProvider = mock(ConnectionProvider.class);
        connection = mock(Connection.class);

        transactionManager =
                new JdbcTransactionManager(connectionProvider);

        when(connectionProvider.getConnection())
                .thenReturn(connection);
    }

    @AfterEach
    void tearDown() {
        TransactionContext.clear();
    }

    @Test
    void shouldCommitTransactionSuccessfully() throws SQLException {

        String result = transactionManager.executeInTransaction(() -> "Transaction completed");

        assertEquals("Transaction completed", result);

        verify(connection).setAutoCommit(false);
        verify(connection).commit();
        verify(connection, never()).rollback();
        verify(connectionProvider).releaseConnection(connection);
    }

    @Test
    void shouldRollbackTransactionWhenOperationFails() throws SQLException{

        RuntimeException expectedException =
                new RuntimeException("Simulated database failure");

        RuntimeException actualException = assertThrows(
                RuntimeException.class,
                () -> transactionManager.executeInTransaction(() -> {
                    throw expectedException;
                })
        );

        assertSame(expectedException, actualException);

        verify(connection).setAutoCommit(false);
        verify(connection, never()).commit();
        verify(connection).rollback();
        verify(connectionProvider).releaseConnection(connection);
    }

    @Test
    void shouldReuseSameConnectionForNestedTransactions() throws SQLException {

        String result = transactionManager.executeInTransaction(() -> {

            Connection outerConnection =
                    TransactionContext.getCurrentConnection();

            String nestedResult =
                    transactionManager.executeInTransaction(() -> {

                        Connection innerConnection =
                                TransactionContext.getCurrentConnection();

                        assertSame(outerConnection, innerConnection);

                        return "Nested operation completed";
                    });

            assertEquals("Nested operation completed", nestedResult);

            return "Outer operation completed";
        });

        assertEquals("Outer operation completed", result);

        verify(connectionProvider, times(1)).getConnection();
        verify(connection).setAutoCommit(false);
        verify(connection, times(1)).commit();
        verify(connection, never()).rollback();

        verify(connectionProvider, times(1))
                .releaseConnection(connection);
    }

    @Test
    void shouldRollbackOuterTransactionWhenNestedTransactionFails() throws SQLException {

        DatabaseException exception = assertThrows(
                DatabaseException.class,
                () -> transactionManager.executeInTransaction(() -> {

                    try {
                        transactionManager.executeInTransaction(() -> {
                            throw new RuntimeException(
                                    "Nested transaction failed"
                            );
                        });
                    } catch (RuntimeException e) {

                    }
                    return "Attempting to finish outer transaction";
                })
        );

        assertTrue(exception.getMessage().contains("rollback-only"));
        verify(connection).setAutoCommit(false);
        verify(connection, never()).commit();
        verify(connection).rollback();
        verify(connectionProvider).releaseConnection(connection);
    }

    @Test
    void shouldClearTransactionContextAfterSuccessfulExecution() {

        transactionManager.executeInTransaction(() -> {

            assertNotNull(TransactionContext.getCurrentConnection());

            assertSame(
                    connection,
                    TransactionContext.getCurrentConnection()
            );
        });

        assertNull(TransactionContext.getCurrentConnection());

        verify(connectionProvider).releaseConnection(connection);
    }

    @Test
    void shouldClearTransactionContextAfterFailedExecution() throws SQLException {

        assertThrows(
                RuntimeException.class,
                () -> transactionManager.executeInTransaction(() -> {
                    assertNotNull(
                            TransactionContext.getCurrentConnection()
                    );
                    throw new RuntimeException("Operation failed");
                })
        );

        assertNull(TransactionContext.getCurrentConnection());

        verify(connection).rollback();

        verify(connectionProvider).releaseConnection(connection);
    }

    @Test
    void shouldPreserveOriginalExceptionWhenRollbackFails() throws SQLException {

        RuntimeException originalException =
                new RuntimeException("Business operation failed");

        SQLException rollbackException =
                new SQLException("Rollback failed");

        doThrow(rollbackException)
                .when(connection)
                .rollback();

        RuntimeException actualException = assertThrows(
                RuntimeException.class,
                () -> transactionManager.executeInTransaction(() -> {
                    throw originalException;
                })
        );

        assertSame(originalException, actualException);

        assertEquals(1, actualException.getSuppressed().length);

        assertEquals(
                rollbackException,
                actualException.getSuppressed()[0]
        );

        verify(connection).rollback();
        verify(connection, never()).commit();
        verify(connectionProvider).releaseConnection(connection);
    }

    @Test
    void shouldPreserveOriginalExceptionWhenConnectionReleaseFails() throws SQLException{

        RuntimeException operationException =
                new RuntimeException("Operation failed");

        RuntimeException releaseException =
                new RuntimeException("Connection release failed");

        doThrow(releaseException)
                .when(connectionProvider)
                .releaseConnection(connection);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> transactionManager.executeInTransaction(() -> {
                    throw operationException;
                })
        );

        assertSame(operationException, exception);

        assertEquals(1, exception.getSuppressed().length);

        assertSame(releaseException, exception.getSuppressed()[0]);

        verify(connection).rollback();
    }

    @Test
    void shouldPropagateConnectionReleaseFailureAfterSuccessfulCommit() throws SQLException {

        RuntimeException releaseException =
                new RuntimeException("Connection release failed");

        doThrow(releaseException)
                .when(connectionProvider)
                .releaseConnection(connection);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> transactionManager.executeInTransaction(() -> "SUCCESS")
        );

        assertSame(releaseException, exception);
        verify(connection).commit();
        verify(connection, never()).rollback();
    }

    @Test
    void shouldClearTransactionContextWhenConnectionReleaseFails() {

        doThrow(new RuntimeException("Connection release failed"))
                .when(connectionProvider)
                .releaseConnection(connection);

        assertThrows(
                RuntimeException.class,
                () -> transactionManager.executeInTransaction(() -> "SUCCESS")
        );

        assertNull(TransactionContext.getCurrentConnection());
    }

}
