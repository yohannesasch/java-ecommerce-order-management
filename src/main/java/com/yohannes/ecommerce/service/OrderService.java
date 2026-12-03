package com.yohannes.ecommerce.service;

import com.yohannes.ecommerce.domain.*;
import com.yohannes.ecommerce.exception.BusinessRuleException;
import com.yohannes.ecommerce.exception.ECommerceException;
import com.yohannes.ecommerce.exception.InsufficientStockException;
import com.yohannes.ecommerce.exception.ResourceNotFoundException;
import com.yohannes.ecommerce.repository.CartRepository;
import com.yohannes.ecommerce.repository.CustomerRepository;
import com.yohannes.ecommerce.repository.OrderRepository;
import com.yohannes.ecommerce.repository.ProductRepository;
import com.yohannes.ecommerce.transaction.TransactionManager;
import com.yohannes.ecommerce.validation.ValidationUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Objects;

public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final CartRepository cartRepository;
    private final TransactionManager transactionManager;

    public OrderService(
            OrderRepository orderRepository,
            ProductRepository productRepository,
            CustomerRepository customerRepository,
            CartRepository cartRepository,
            TransactionManager transactionManager
    ) {
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.productRepository = Objects.requireNonNull(productRepository);
        this.customerRepository = Objects.requireNonNull(customerRepository);
        this.cartRepository = Objects.requireNonNull(cartRepository);
        this.transactionManager = Objects.requireNonNull(transactionManager);
    }


    public Order placeOrder(String customerId) {

        return transactionManager.executeInTransaction(() -> {

            ValidationUtils.requireNotBlank(customerId, "Customer ID");

            Customer customer = customerRepository.findById(customerId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Customer not found: " + customerId
                    ));

            if (!customer.isActive()) {
                throw new BusinessRuleException("Customer account is inactive");
            }

            ShoppingCart cart = cartRepository.findByCustomerId(customerId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Shopping cart not found"
                    ));

            if (cart.isEmpty()) {
                throw new BusinessRuleException(
                        "Cannot place an order with an empty cart"
                );
            }

            List<OrderItem> orderItems = new ArrayList<>();
            Map<String, Product> productsToUpdate = new HashMap<>();

            for (CartItem cartItem : cart.getItems()) {

                Product currentProduct = productRepository
                        .findById(cartItem.getProduct().getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Product not found: " + cartItem.getProduct().getId()
                        ));

                if (!currentProduct.isActive()) {
                    throw new BusinessRuleException(
                            "Product is inactive: " + currentProduct.getName()
                    );
                }

                if (currentProduct.getStockQuantity() < cartItem.getQuantity()) {
                    throw new InsufficientStockException(
                            "Insufficient stock for product: " + currentProduct.getName()
                    );
                }

                orderItems.add(new OrderItem(
                        currentProduct.getId(),
                        currentProduct.getName(),
                        currentProduct.getPrice(),
                        cartItem.getQuantity()
                ));

                productsToUpdate.put(
                        currentProduct.getId(),
                        currentProduct.withStockQuantity(
                                currentProduct.getStockQuantity() - cartItem.getQuantity()
                        )
                );
            }

            Order order = new Order(
                    UUID.randomUUID().toString(),
                    customerId,
                    orderItems
            );

            for (Product product : productsToUpdate.values()) {
                productRepository.save(product);
            }
            orderRepository.save(order);

            cart.clear();
            cartRepository.save(cart);

            return order;
        });
    }


    public Order findOrderById(String orderId) {

        ValidationUtils.requireNotBlank(orderId, "Order ID");

        return orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found " + orderId)
                );
    }

    public List<Order> getCustomerOrders(String customerId) {

        ValidationUtils.requireNotBlank(customerId, "Customer ID");

        if (!customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException(
                    "Customer not found: " + customerId
            );
        }

        return orderRepository.findByCustomerId(customerId);
    }


    public Order confirmOrder(String orderId) {

        return transactionManager.executeInTransaction(() -> {

            Order order = findOrderById(orderId);

            order.confirm();

            orderRepository.save(order);

            return order;
        });
    }

    public Order shipOrder(String orderId) {

        return transactionManager.executeInTransaction(() -> {

            Order order = findOrderById(orderId);

            order.ship();

            orderRepository.save(order);

            return order;
        });
    }

    public Order deliverOrder(String orderId) {

        return transactionManager.executeInTransaction(() -> {

            Order order = findOrderById(orderId);

            order.deliver();

            orderRepository.save(order);

            return order;
        });
    }



    public Order cancelOrder(String orderId) {

        return transactionManager.executeInTransaction(() -> {

            Order order = findOrderById(orderId);

            if (order.getStatus() != OrderStatus.PLACED
                    && order.getStatus() != OrderStatus.CONFIRMED) {

                throw new BusinessRuleException(
                        "Only placed or confirmed orders can be cancelled."
                );
            }

            Map<String, Product> restoredProducts = new HashMap<>();

            for (OrderItem item : order.getItems()) {

                Product product = productRepository.findById(item.getProductId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Product not found: " + item.getProductId()
                        ));

                int restoredStock = Math.addExact(
                        product.getStockQuantity(),
                        item.getQuantity()
                );

                restoredProducts.put(
                        product.getId(),
                        product.withStockQuantity(restoredStock)
                );
            }

            for (Product product : restoredProducts.values()) {
                productRepository.save(product);
            }

            order.cancel();
            orderRepository.save(order);

            return order;
        });
    }

}
