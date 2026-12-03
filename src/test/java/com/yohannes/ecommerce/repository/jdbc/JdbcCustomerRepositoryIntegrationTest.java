package com.yohannes.ecommerce.repository.jdbc;

import com.yohannes.ecommerce.config.DatabaseConnectionPool;
import com.yohannes.ecommerce.domain.Customer;
import com.yohannes.ecommerce.exception.DatabaseException;
import com.yohannes.ecommerce.transaction.ConnectionProvider;
import com.yohannes.ecommerce.transaction.JdbcConnectionProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcCustomerRepositoryIntegrationTest {

    private static JdbcCustomerRepository customerRepository;
    private static ConnectionProvider connectionProvider;

    @BeforeAll
    static void setUp() {
        DatabaseConnectionPool.initialize();

        connectionProvider = new JdbcConnectionProvider();

        customerRepository =
                new JdbcCustomerRepository(connectionProvider);
    }

    @BeforeEach
    void setUpEachTest() {

    }

    @Test
    void save_shouldInsertNewCustomer() {
        // arrange
        String customerId = "TEST-" + java.util.UUID.randomUUID();

        Customer customer = new Customer(
                customerId,
                "Test Customer",
                "test-" + customerId + "@example.com",
                true
        );

        // act
        customerRepository.save(customer);

        // assert
        assertTrue(customerRepository.existsById(customerId));

        // cleanup
        customerRepository.deleteById(customerId);
    }

    @Test
    void findById_shouldReturnCustomerWhenExists() {

        // arrange
        String customerId = "TEST-" + java.util.UUID.randomUUID();

        Customer customer = new Customer(
                customerId,
                "John Doe",
                "john-" + customerId + "@example.com",
                true
        );

        customerRepository.save(customer);

        //act

        Customer foundCustomer = customerRepository
                .findById(customerId)
                .orElseThrow();

        //assert
        assertEquals(customer.getId(), foundCustomer.getId());
        assertEquals(customer.getName(), foundCustomer.getName());
        assertEquals(customer.getEmail(), foundCustomer.getEmail());
        assertEquals(customer.isActive(), foundCustomer.isActive());

        //cleanup
        customerRepository.deleteById(customerId);
    }

    @Test
    void findById_shouldReturnEmptyWhenCustomerDoesNotExist() {
        //arrange
        String customerId = "MISSING-" + java.util.UUID.randomUUID();

        //act
        var result = customerRepository.findById(customerId);

        //assert
        assertTrue(result.isEmpty());
    }

    @Test
    void findByEmail_shouldReturnCustomerWhenEmailExists() {
        String customerId = "TEST-" + java.util.UUID.randomUUID();

        Customer customer = new Customer(
                customerId,
                "Felagot Abera",
                "felagot-" + customerId + "@example.com",
                true
        );

        customerRepository.save(customer);

        Customer foundCustomer = customerRepository
                .findByEmail(customer.getEmail())
                .orElseThrow();

        assertEquals(customer.getId(), foundCustomer.getId());
        assertEquals(customer.getName(), foundCustomer.getName());
        assertEquals(customer.getEmail(), foundCustomer.getEmail());

        customerRepository.deleteById(customerId);
    }

    @Test
    void findByEmail_shouldIgnoreCase() {
        String customerId = "TEST-" + java.util.UUID.randomUUID();

        Customer customer = new Customer(
                customerId,
                "Aklil Mitike",
                "Aklil-" +  customerId + "@example.com",
                true
        );

        customerRepository.save(customer);

        Customer foundCustomer = customerRepository
                .findByEmail(customer.getEmail().toUpperCase())
                .orElseThrow();

        assertEquals(customerId, foundCustomer.getId());

        customerRepository.deleteById(customerId);
    }

    @Test
    void findByEmail_shouldReturnEmptyWhenEmailDoesNotExist() {
        String email = "missing-" + UUID.randomUUID() + "@example.com";

        var result = customerRepository.findByEmail(email);

        assertTrue(result.isEmpty());
    }

    @Test
    void findAll_shouldReturnAllCustomers() {
        String firstId = "TEST-" + UUID.randomUUID();
        String secondId = "TEST-" + UUID.randomUUID();

        Customer firstCustomer = new Customer(
                firstId,
                "Amanuel Chaka",
                "amanuel-" + firstId + "@example.com",
                true
        );

        Customer secondCustomer = new Customer(
                secondId,
                "Yohannes Girma",
                "yohannes-" + secondId + "@example.com",
                false
        );

        customerRepository.save(firstCustomer);
        customerRepository.save(secondCustomer);

        List<Customer> customers = customerRepository.findAll();

        assertTrue(customers.stream()
                .anyMatch(customer -> customer.getId().equals(firstId)));

        assertTrue(customers.stream()
                .anyMatch(customer -> customer.getId().equals(secondId)));

        customerRepository.deleteById(firstId);
        customerRepository.deleteById(secondId);
    }

    @Test
    void existsById_shouldReturnTrueWhenCustomerExists() {
        String customerId = "TEST-" + UUID.randomUUID();

        Customer customer = new Customer(
                customerId,
                "Chala Hiko",
                "Chala-" + customerId + "@example.com",
                true
        );

        customerRepository.save(customer);

        assertTrue(customerRepository.existsById(customerId));

        customerRepository.deleteById(customerId);
    }

    @Test
    void existsById_shouldReturnFalseWhenCustomerDoesNotExist() {
        String  customerId = "TEST-" + UUID.randomUUID();

        assertFalse(customerRepository.existsById(customerId));
    }

    @Test
    void deleteById_shouldDeleteExistingCustomer() {
        String  customerId = "TEST-" + UUID.randomUUID();

        Customer customer = new Customer(
                customerId,
                "Daniel",
                "daniel-" + customerId + "@example",
                true
        );

        customerRepository.save(customer);

        assertTrue(customerRepository.existsById(customerId));

        customerRepository.deleteById(customerId);

        assertFalse(customerRepository.existsById(customerId));
    }

    @Test
    void deleteById_shouldDoNothingWhenCustomerDoesNotExist() {
        String  customerId = "MISSING-" + UUID.randomUUID();

        assertDoesNotThrow(() ->
                customerRepository.deleteById(customerId));

    }

    @Test
    void save_shouldUpdateExistingCustomer() {
        String customerId = "TEST-" + UUID.randomUUID();

        Customer originalCustomer = new Customer(
                customerId,
                "Eyob Mengistu",
                "eyob-" + customerId + "@example.com",
                true
        );

        customerRepository.save(originalCustomer);

        Customer updateCustomer = new Customer(
                customerId,
                "Akwak",
                "akwak-" + customerId + "@example.com",
                false
        );

        customerRepository.save(updateCustomer);

        Customer foundCustomer = customerRepository
                .findById(customerId)
                .orElseThrow();

        assertEquals("Akwak", foundCustomer.getName());
        assertEquals("akwak-" + customerId + "@example.com",
                foundCustomer.getEmail());
        assertFalse(foundCustomer.isActive());

        customerRepository.deleteById(customerId);
    }

    @Test
    void save_shouldNotModifyAnotherCustomerWhenEmailAlreadyExists() {
        String fiirstId = "TEST-" + UUID.randomUUID();
        String secondId = "TEST-" + UUID.randomUUID();

        String email = "shared-" + UUID.randomUUID() + "@example.com";

        Customer firstCustomer = new Customer(
                fiirstId,
                "Oliyad",
                email,
                true
        );

        Customer secondCustomer = new Customer(
                secondId,
                "Oliyad",
                email,
                false
        );

        try {
            customerRepository.save(firstCustomer);

            assertThrows(DatabaseException.class,
                    () -> customerRepository.save(secondCustomer));

            Customer foundCustomer = customerRepository
                    .findById(fiirstId)
                    .orElseThrow();

            assertEquals("Oliyad", foundCustomer.getName());
            assertEquals(email, foundCustomer.getEmail());
            assertTrue(foundCustomer.isActive());

            assertFalse(customerRepository.existsById(secondId));

        } finally {
            customerRepository.deleteById(fiirstId);
            customerRepository.deleteById(secondId);
        }
    }

    @Test
    void save_shouldPreserveRegisteredAt() {
        String customerId = "TEST-" + UUID.randomUUID();

        Instant registeredAt = Instant.parse("2026-12-02T10:30:45.123456Z");

        Customer customer = new Customer(
                customerId,
                "John Doe",
                "john-" + customerId + "@example.com",
                true,
                registeredAt
        );

        try {
            customerRepository.save(customer);

            Customer foundCustomer = customerRepository
                    .findById(customerId)
                    .orElseThrow();

            assertEquals(
                    registeredAt,
                    foundCustomer.getRegisteredAt()
            );

        } finally {
            customerRepository.deleteById(customerId);
        }
    }

    @Test
    void save_shouldNotCreateDuplicateCustomerWhenUpdating() {
        String customerId = "TEST-" + UUID.randomUUID();

        Customer originalCustomer = new Customer(
                customerId,
                "John Doe",
                "john-" + customerId + "@example.com",
                true
        );

        Customer updatedCustomer = new Customer(
                customerId,
                "John Smith",
                "smith-" + customerId + "@example.com",
                false
        );

        try {
            customerRepository.save(originalCustomer);
            customerRepository.save(updatedCustomer);

            List<Customer> customers = customerRepository.findAll();

            long matchingCustomers = customers.stream()
                    .filter(customer -> customer.getId().equals(customerId))
                    .count();

            assertEquals(1, matchingCustomers);

            Customer foundCustomer = customerRepository
                    .findById(customerId)
                    .orElseThrow();

            assertEquals("John Smith", foundCustomer.getName());

        } finally {
            customerRepository.deleteById(customerId);
        }
    }
}
