package com.yohannes.ecommerce.repository.jdbc;

import com.yohannes.ecommerce.config.DatabaseConnectionPool;
import com.yohannes.ecommerce.domain.Customer;
import com.yohannes.ecommerce.domain.Product;
import com.yohannes.ecommerce.domain.ProductCategory;
import com.yohannes.ecommerce.domain.ShoppingCart;
import com.yohannes.ecommerce.transaction.JdbcConnectionProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcCartRepositoryIntegrationTest {

    private static JdbcCartRepository cartRepository;
    private static JdbcCustomerRepository customerRepository;
    private static JdbcProductRepository productRepository;

    @BeforeAll
    static void setUp() {
        DatabaseConnectionPool.initialize();

        JdbcConnectionProvider connectionProvider =
                new JdbcConnectionProvider();

        cartRepository = new JdbcCartRepository(connectionProvider);
        customerRepository = new JdbcCustomerRepository(connectionProvider);
        productRepository = new JdbcProductRepository(connectionProvider);
    }

    private Customer createCustomer() {
        String id = generateId();

        Customer customer = new Customer(
                id,
                "Cart Test Customer",
                "cart-" + UUID.randomUUID() + "@example.com",
                true
        );

        customerRepository.save(customer);

        return customer;
    }

    private Product createProduct() {
        String  id = generateId();

        Product product = new Product(
                id,
                "Cart Test Product",
                "Product used for cart integration testing",
                ProductCategory.ELECTRONICS,
                new BigDecimal("100.50"),
                50,
                true
        );

        productRepository.save(product);

        return product;
    }

    private String generateId() {
        return "TEST-" + UUID.randomUUID();
    }

    private void cleanUp(String  customerId, String... productIds) {
        cartRepository.deleteByCustomerId(customerId);

        for (String productId : productIds) {
            productRepository.deleteById(productId);
        }

        customerRepository.deleteById(customerId);
    }

    @Test
    void save_shouldCreateEmptyCart() {
        Customer customer = createCustomer();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cartRepository.save(cart);

            assertTrue(cartRepository.existsByCustomerId(customer.getId()));

            ShoppingCart savedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertEquals(customer.getId(), savedCart.getCustomerId());
            assertTrue(savedCart.isEmpty());

        } finally {
            cleanUp(customer.getId());
        }
    }

    @Test
    void save_shouldPersistCartWithMultipleItems() {
        Customer customer = createCustomer();
        Product product1 = createProduct();
        Product product2 = createProduct();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cart.addItem(product1, 2);
            cart.addItem(product2, 3);

            cartRepository.save(cart);

            ShoppingCart savedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertEquals(2, savedCart.getItems().size());

            var itemsByProductId = savedCart.getItems().stream()
                    .collect(java.util.stream.Collectors.toMap(
                            item -> item.getProduct().getId(), // or item.getProductId() depending on CartItem's getter
                            item -> item.getQuantity()
                    ));

            assertEquals(2, itemsByProductId.get(product1.getId()));
            assertEquals(3, itemsByProductId.get(product2.getId()));

        } finally {
            cleanUp(customer.getId(), product1.getId(), product2.getId());
        }
    }

    @Test
    void save_shouldUpdateExistingCart() {
        Customer customer = createCustomer();
        Product product1 = createProduct();
        Product product2 = createProduct();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());
            cart.addItem(product1, 2);

            cartRepository.save(cart);

            cart.addItem(product2, 4);

            cartRepository.save(cart);

            ShoppingCart savedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertEquals(2, savedCart.getItems().size());

        } finally {
            cleanUp(customer.getId(), product1.getId(), product2.getId());
        }
    }

    @Test
    void save_shouldClearRemovedItems() {
        Customer customer = createCustomer();
        Product product1 = createProduct();
        Product product2 = createProduct();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cart.addItem(product1, 2);
            cart.addItem(product2, 3);

            cartRepository.save(cart);

            cart.removeItem(product1.getId());

            cartRepository.save(cart);

            ShoppingCart savedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertEquals(1, savedCart.getItems().size());
            assertEquals(
                    product2.getId(),
                    savedCart.getItems().get(0).getProduct().getId()
            );

        } finally {
            cleanUp(customer.getId(), product1.getId(), product2.getId());
        }
    }

    @Test
    void save_shouldUpdateExistingItemQuantity() {
        Customer customer = createCustomer();
        Product product = createProduct();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cart.addItem(product, 2);
            cartRepository.save(cart);

            cart.updateQuantity(product.getId(), 5);

            cartRepository.save(cart);

            ShoppingCart savedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertEquals(5, savedCart.getItems().get(0).getQuantity());

        } finally {
            cleanUp(customer.getId(), product.getId());
        }
    }


    @Test
    void findByCustomerId_shouldReturnCartWhenCartExists() {
        Customer customer = createCustomer();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cartRepository.save(cart);

            ShoppingCart savedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertEquals(customer.getId(), savedCart.getCustomerId());

        } finally {
            cleanUp(customer.getId());
        }
    }

    @Test
    void findByCustomerId_shouldReturnCartWithAllItems() {
        Customer customer = createCustomer();
        Product product1 = createProduct();
        Product product2 = createProduct();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cart.addItem(product1, 2);
            cart.addItem(product2, 4);

            cartRepository.save(cart);

            ShoppingCart savedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertEquals(2, savedCart.getItems().size());

            assertTrue(savedCart.getItems().stream()
                    .anyMatch(item ->
                            item.getProduct().getId().equals(product1.getId())
                                    && item.getQuantity() == 2
                    ));

            assertTrue(savedCart.getItems().stream()
                    .anyMatch(item ->
                            item.getProduct().getId().equals(product2.getId())
                                    && item.getQuantity() == 4
                    ));

        } finally {
            cleanUp(customer.getId(), product1.getId(), product2.getId());
        }
    }

    @Test
    void findByCustomerId_shouldReturnEmptyCartWhenCartHasNoItems() {
        Customer customer = createCustomer();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cartRepository.save(cart);

            ShoppingCart savedCart = cartRepository
                    .findByCustomerId(customer.getId())
                    .orElseThrow();

            assertTrue(savedCart.isEmpty());
            assertEquals(0, savedCart.getItems().size());

        } finally {
            cleanUp(customer.getId());
        }
    }

    @Test
    void findByCustomerId_shouldReturnEmptyWhenCartDoesNotExist() {
        String customerId = generateId();

        assertTrue(
                cartRepository.findByCustomerId(customerId).isEmpty()
        );
    }

    @Test
    void existsByCustomerId_shouldReturnTrueWhenCartExists() {
        Customer customer = createCustomer();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cartRepository.save(cart);

            assertTrue(
                    cartRepository.existsByCustomerId(customer.getId())
            );

        } finally {
            cleanUp(customer.getId());
        }
    }

    @Test
    void existsByCustomerId_shouldReturnFalseWhenCartDoesNotExist() {
        String customerId = generateId();

        assertFalse(
                cartRepository.existsByCustomerId(customerId)
        );
    }

    @Test
    void deleteByCustomerId_shouldDeleteExistingCart() {
        Customer customer = createCustomer();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cartRepository.save(cart);

            cartRepository.deleteByCustomerId(customer.getId());

            assertFalse(
                    cartRepository.existsByCustomerId(customer.getId())
            );

        } finally {
            cleanUp(customer.getId());
        }
    }

    @Test
    void deleteByCustomerId_shouldDeleteCartItemsThroughCascade() {
        Customer customer = createCustomer();
        Product product = createProduct();

        try {
            ShoppingCart cart = new ShoppingCart(customer.getId());

            cart.addItem(product, 3);

            cartRepository.save(cart);

            cartRepository.deleteByCustomerId(customer.getId());

            assertDoesNotThrow(
                    () -> productRepository.deleteById(product.getId())
            );

        } finally {
            cleanUp(customer.getId(), product.getId());
        }

    }

    @Test
    void deleteByCustomerId_shouldDoNothingWhenCartDoesNotExist() {
        String customerId = generateId();

        assertDoesNotThrow(
                () -> cartRepository.deleteByCustomerId(customerId)
        );

        assertFalse(cartRepository.existsByCustomerId(customerId));
    }



}
