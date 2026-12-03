

CREATE TABLE customers (

    id VARCHAR(50) PRIMARY KEY,

    name VARCHAR(100) NOT NULL,

    email VARCHAR(255) NOT NULL,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    registered_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT uk_customers_email UNIQUE (email)

);





CREATE TABLE products (

    id VARCHAR(50) PRIMARY KEY,

    name VARCHAR(150) NOT NULL,

    description VARCHAR(1000),

    category VARCHAR(50) NOT NULL,

    price DECIMAL(12, 2) NOT NULL,

    stock_quantity INT NOT NULL DEFAULT 0,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    CONSTRAINT chk_products_price
        CHECK (price > 0),

    CONSTRAINT chk_products_stock
        CHECK (stock_quantity >= 0),

    CONSTRAINT chk_products_category
        CHECK (
                category IN (
                            'ELECTRONICS',
                            'CLOTHING',
                            'BOOKS',
                            'FOOD',
                            'OTHER'
                )
       )
);






CREATE TABLE shopping_carts (

    customer_id VARCHAR(50) PRIMARY KEY,

    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT fk_shopping_carts_customer
            FOREIGN KEY (customer_id)
            REFERENCES customers(id)
            ON DELETE CASCADE
);






CREATE TABLE cart_items (

    customer_id VARCHAR(50) NOT NULL,

    product_id VARCHAR(50) NOT NULL,

    quantity INT NOT NULL,

    PRIMARY KEY (customer_id, product_id),

    CONSTRAINT chk_cart_items_quantity
        CHECK ( quantity > 0 ),

    CONSTRAINT fk_cart_items_cart
        FOREIGN KEY (customer_id)
        REFERENCES shopping_carts(customer_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_cart_items_product
        FOREIGN KEY (product_id)
        REFERENCES products(id)
        ON DELETE RESTRICT
);







CREATE TABLE orders (

    id VARCHAR(50) PRIMARY KEY,

    customer_id VARCHAR(50) NOT NULL,

    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    total_amount DECIMAL(12, 2) NOT NULL,

    status VARCHAR(30) NOT NULL,

    CONSTRAINT chk_orders_total
        CHECK ( total_amount > 0 ),

    CONSTRAINT chk_orders_status
        CHECK (
            status IN (
                       'PLACED',
                       'CONFIRMED',
                       'SHIPPED',
                       'DELIVERED',
                       'CANCELLED'
                )
            ),

    CONSTRAINT fk_orders_customer
        FOREIGN KEY (customer_id)
        REFERENCES customers(id)
        ON DELETE RESTRICT,

    INDEX idx_orders_customer_created (customer_id, created_at),

    INDEX idx_orders_status (status)

);





CREATE TABLE order_items (

    order_id VARCHAR(50) NOT NULL,

    product_id VARCHAR(50) NOT NULL,

    product_name VARCHAR(150) NOT NULL,

    unit_price DECIMAL(12, 2) NOT NULL,

    quantity INT NOT NULL,

    PRIMARY KEY (order_id, product_id),

    CONSTRAINT chk_order_items_price
        CHECK ( unit_price > 0 ),

    CONSTRAINT chk_order_items_quantity
        CHECK ( quantity > 0 ),

    CONSTRAINT fk_order_items_order
        FOREIGN KEY (order_id)
        REFERENCES orders(id)
        ON DELETE RESTRICT,

    INDEX idx_order_items_product (product_id)

);