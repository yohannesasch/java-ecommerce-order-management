package com.yohannes.ecommerce.exception;

public class DatabaseException extends ECommerceException {
    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
