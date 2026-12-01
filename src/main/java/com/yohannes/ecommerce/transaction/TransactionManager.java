package com.yohannes.ecommerce.transaction;

import java.util.function.Supplier;

public interface TransactionManager {

    <T> T executeInTransaction(Supplier<T> operation);

    void executeInTransaction(Runnable operation);
}
