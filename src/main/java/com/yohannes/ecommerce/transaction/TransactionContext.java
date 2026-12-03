package com.yohannes.ecommerce.transaction;

import java.sql.Connection;

public class TransactionContext {

    private static final ThreadLocal<Connection> CURRENT_CONNECTION =
            new ThreadLocal<>();

    private static final ThreadLocal<Boolean> ROLLBACK_ONLY =
            ThreadLocal.withInitial(() -> false);

    private TransactionContext() {

    }

    static Connection getCurrentConnection() {
        return CURRENT_CONNECTION.get();
    }

    static void setCurrentConnection(Connection connection) {
        CURRENT_CONNECTION.set(connection);
    }

    static void setRollbackOnly() {
        ROLLBACK_ONLY.set(true);
    }

    static boolean isRollbackOnly() {
        return ROLLBACK_ONLY.get();
    }

    static void clear() {
        CURRENT_CONNECTION.remove();
        ROLLBACK_ONLY.remove();
    }
}
