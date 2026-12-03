package com.yohannes.ecommerce.repository.jdbc;

import com.yohannes.ecommerce.config.DatabaseConnectionPool;
import com.yohannes.ecommerce.domain.Product;
import com.yohannes.ecommerce.domain.ProductCategory;
import com.yohannes.ecommerce.transaction.ConnectionProvider;
import com.yohannes.ecommerce.transaction.JdbcConnectionProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcProductRepositoryIntegrationTest {

    private static JdbcProductRepository productRepository;

    @BeforeAll
    static void setUp() {
        DatabaseConnectionPool.initialize();

        ConnectionProvider connectionProvider =
                new JdbcConnectionProvider();

        productRepository =
                new JdbcProductRepository(connectionProvider);
    }


    @Test
    void save_shouldInsertNewProduct() {
        //arrange
        String productId = "TEST-" + UUID.randomUUID();

        Product product = new Product(
                productId,
                "Test Laptop",
                "Integration test laptop",
                ProductCategory.ELECTRONICS,
                new BigDecimal("45000.00"),
                10,
                true
        );

        try {
            //act
            productRepository.save(product);

            //assert
            assertTrue(productRepository.existsById(productId));
        } finally {
            productRepository.deleteById(productId);
        }
    }

    @Test
    void findById_shouldReturnProductWhenExists() {
        //arrange
        String productId = "TEST-" + UUID.randomUUID();

        Product product = new Product(
                productId,
                "Test Phone",
                "Integration test Phone",
                ProductCategory.ELECTRONICS,
                new BigDecimal("25000.00"),
                5,
                true
        );

        try {
            productRepository.save(product);

            var result = productRepository.findById(productId);

            assertTrue(result.isPresent());
            assertEquals(productId, result.get().getId());
            assertEquals("Test Phone", result.get().getName());
            assertEquals(new BigDecimal("25000.00"), result.get().getPrice());
            assertEquals(5, result.get().getStockQuantity());
            assertEquals(ProductCategory.ELECTRONICS, result.get().getCategory());
            assertTrue(result.get().isActive());
        } finally {
            productRepository.deleteById(productId);
        }
    }

    @Test
    void findById_shouldReturnEmptyWhenProductDoesNotExist() {
        String productId = "MISSING-" + UUID.randomUUID();

        var result = productRepository.findById(productId);

        assertTrue(result.isEmpty());
    }

    @Test
    void findAll_shouldReturnAllProducts() {
        String firstId = "TEST-" + UUID.randomUUID();
        String secondId = "TEST-" + UUID.randomUUID();

        Product firstProduct = new Product(
                firstId,
                "Test Keyboard",
                "Mechanical keyboard",
                ProductCategory.ELECTRONICS,
                new BigDecimal("1500.00"),
                20,
                true
        );

        Product secondProduct = new Product(
                secondId,
                "Test Book",
                "Java programming book",
                ProductCategory.BOOKS,
                new BigDecimal("800.00"),
                15,
                true
        );

        try {
            productRepository.save(firstProduct);
            productRepository.save(secondProduct);

            var products = productRepository.findAll();

            assertTrue(products.stream()
                    .anyMatch(product -> product.getId().equals(firstId)));

            assertTrue(products.stream()
                    .anyMatch(product -> product.getId().equals(secondId)));

        } finally {
            productRepository.deleteById(firstId);
            productRepository.deleteById(secondId);
        }
    }

    @Test
    void existsById_shouldReturnTrueWhenProductExists() {
        String productId = "TEST-" + UUID.randomUUID();

        Product product = new Product(
                productId,
                "Test Monitor",
                "Integration test monitor",
                ProductCategory.ELECTRONICS,
                new BigDecimal("12000.00"),
                8,
                true
        );

        try {
            productRepository.save(product);

            assertTrue(productRepository.existsById(productId));

        } finally {
            productRepository.deleteById(productId);
        }
    }

    @Test
    void existsById_shouldReturnFalseWhenProductDoesNotExist() {
        String productId = "MISSING-" + UUID.randomUUID();

        assertFalse(productRepository.existsById(productId));
    }

    @Test
    void deleteById_shouldDeleteExistingProduct() {
        String productId = "TEST-" + UUID.randomUUID();

        Product product = new Product(
                productId,
                "Test Mouse",
                "Wireless mouse",
                ProductCategory.ELECTRONICS,
                new BigDecimal("900.00"),
                12,
                true
        );

        productRepository.save(product);

        try {
            assertTrue(productRepository.existsById(productId));

            productRepository.deleteById(productId);

            assertFalse(productRepository.existsById(productId));

        } finally {
            productRepository.deleteById(productId);
        }
    }

    @Test
    void deleteById_shouldDoNothingWhenProductDoesNotExist() {
        String productId = "MISSING-" + UUID.randomUUID();

        assertDoesNotThrow(() ->
                productRepository.deleteById(productId)
        );

        assertFalse(productRepository.existsById(productId));
    }

    @Test
    void save_shouldUpdateExistingProduct() {
        String productId = "TEST-" + UUID.randomUUID();

        Product originalProduct = new Product(
                productId,
                "Original Product",
                "Original description",
                ProductCategory.ELECTRONICS,
                new BigDecimal("1000.00"),
                10,
                true
        );

        Product updatedProduct = new Product(
                productId,
                "Updated Product",
                "Updated description",
                ProductCategory.ELECTRONICS,
                new BigDecimal("1500.00"),
                25,
                false
        );

        try {
            productRepository.save(originalProduct);
            productRepository.save(updatedProduct);

            var result = productRepository.findById(productId);

            assertTrue(result.isPresent());
            assertEquals("Updated Product", result.get().getName());
            assertEquals("Updated description", result.get().getDescription());
            assertEquals(new BigDecimal("1500.00"), result.get().getPrice());
            assertEquals(25, result.get().getStockQuantity());
            assertFalse(result.get().isActive());

        } finally {
            productRepository.deleteById(productId);
        }
    }

    @Test
    void save_shouldPreservePricePrecision() {
        String productId = "TEST-" + UUID.randomUUID();

        BigDecimal expectedPrice = new BigDecimal("1234.56");

        Product product = new Product(
                productId,
                "Precision Test Product",
                "Testing decimal precision",
                ProductCategory.OTHER,
                expectedPrice,
                5,
                true
        );

        try {
            productRepository.save(product);

            var result = productRepository.findById(productId);

            assertTrue(result.isPresent());
            assertEquals(
                    0,
                    expectedPrice.compareTo(result.get().getPrice())
            );

        } finally {
            productRepository.deleteById(productId);
        }
    }

    @Test
    void save_shouldNotCreateDuplicateProductWhenUpdating() {
        String productId = "TEST-" + UUID.randomUUID();

        Product firstProduct = new Product(
                productId,
                "First Version",
                "First description",
                ProductCategory.OTHER,
                new BigDecimal("500.00"),
                5,
                true
        );

        Product secondProduct = new Product(
                productId,
                "Second Version",
                "Second description",
                ProductCategory.OTHER,
                new BigDecimal("700.00"),
                10,
                true
        );

        try {
            productRepository.save(firstProduct);
            productRepository.save(secondProduct);

            var products = productRepository.findAll();

            long matchingProducts = products.stream()
                    .filter(product -> product.getId().equals(productId))
                    .count();

            assertEquals(1, matchingProducts);

        } finally {
            productRepository.deleteById(productId);
        }
    }

}
