package com.yohannes.ecommerce.transaction;

import java.sql.Connection;

public interface ConnectionProvider {

    Connection getConnection();

    void releaseConnection(Connection connection);
}
