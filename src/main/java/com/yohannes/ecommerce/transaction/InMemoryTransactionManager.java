package com.yohannes.ecommerce.transaction;

import java.util.function.Supplier;

public class InMemoryTransactionManager implements TransactionManager{

    @Override
    public <T> T executeInTransaction(Supplier<T> operation) {
        return operation.get();
    }

    @Override
    public void executeInTransaction(Runnable operation) {
        operation.run();
    }
}
