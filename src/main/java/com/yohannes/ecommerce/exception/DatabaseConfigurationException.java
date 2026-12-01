package com.yohannes.ecommerce.exception;

public class DatabaseConfigurationException extends ECommerceException {
    public DatabaseConfigurationException(String message) {
        super(message);
    }

    public DatabaseConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
