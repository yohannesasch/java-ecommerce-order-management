package com.yohannes.ecommerce;

import com.yohannes.ecommerce.config.DatabaseConnectionPool;
import com.yohannes.ecommerce.console.*;
import com.yohannes.ecommerce.reporting.ReportingService;
import com.yohannes.ecommerce.repository.CartRepository;
import com.yohannes.ecommerce.repository.CustomerRepository;
import com.yohannes.ecommerce.repository.OrderRepository;
import com.yohannes.ecommerce.repository.ProductRepository;
import com.yohannes.ecommerce.repository.jdbc.JdbcCartRepository;
import com.yohannes.ecommerce.repository.jdbc.JdbcCustomerRepository;
import com.yohannes.ecommerce.repository.jdbc.JdbcOrderRepository;
import com.yohannes.ecommerce.repository.jdbc.JdbcProductRepository;
import com.yohannes.ecommerce.service.CartService;
import com.yohannes.ecommerce.service.CustomerService;
import com.yohannes.ecommerce.service.OrderService;
import com.yohannes.ecommerce.service.ProductService;
import com.yohannes.ecommerce.transaction.ConnectionProvider;
import com.yohannes.ecommerce.transaction.JdbcConnectionProvider;
import com.yohannes.ecommerce.transaction.JdbcTransactionManager;
import com.yohannes.ecommerce.transaction.TransactionManager;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        DatabaseConnectionPool.initialize();

        try (Scanner scanner = new Scanner(System.in)) {

            ConnectionProvider connectionProvider =
                    new JdbcConnectionProvider();

            TransactionManager transactionManager =
                    new JdbcTransactionManager(connectionProvider);

            CustomerRepository customerRepository =
                    new JdbcCustomerRepository(connectionProvider);

            ProductRepository productRepository =
                    new JdbcProductRepository(connectionProvider);

            CartRepository cartRepository =
                    new JdbcCartRepository(connectionProvider);

            OrderRepository orderRepository =
                    new JdbcOrderRepository(connectionProvider);





            // product service
            ProductService productService =
                    new ProductService(productRepository);

            ProductConsole productConsole =
                    new ProductConsole(productService, scanner);




            // customer service
            CustomerService customerService =
                    new CustomerService(customerRepository);

            CustomerConsole customerConsole =
                    new CustomerConsole(customerService, scanner);






            //cart service
            CartService cartService =
                    new CartService(
                            cartRepository,
                            customerRepository,
                            productRepository,
                            transactionManager
                    );

            CartConsole cartConsole =
                    new CartConsole(cartService, scanner);






            //order service
            OrderService orderService =
                    new OrderService(
                            orderRepository,
                            productRepository,
                            customerRepository,
                            cartRepository,
                            transactionManager
                    );

            OrderConsole orderConsole =
                    new OrderConsole(orderService, scanner);





            //reporting
            ReportingService reportingService =
                    new ReportingService(
                            orderRepository,
                            customerRepository,
                            productRepository
                    );

            ReportsConsole reportsConsole =
                    new ReportsConsole(reportingService, scanner);



            //Main console
            ConsoleApplication application =
                    new ConsoleApplication(
                            scanner,
                            productConsole,
                            customerConsole,
                            cartConsole,
                            orderConsole,
                            reportsConsole
                    );
            application.run();

        }
    }
}