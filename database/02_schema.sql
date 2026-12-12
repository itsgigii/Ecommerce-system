-- Run ONCE as root (or any user allowed to create tables) after 01_create_database_and_user.sql.
USE savanna_mart;

CREATE TABLE IF NOT EXISTS customers (
    id         VARCHAR(20)  NOT NULL,
    name       VARCHAR(100) NOT NULL,
    email      VARCHAR(150) NOT NULL,
    phone      VARCHAR(20)  NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_customers_email (email)
) ENGINE = InnoDB;

-- One table for all product categories (Physical / Digital / Subscription).
-- Columns that do not apply to a category stay NULL; the CHECK makes sure the right ones are filled.
CREATE TABLE IF NOT EXISTS products (
    id            VARCHAR(20)   NOT NULL,
    name          VARCHAR(150)  NOT NULL,
    category      ENUM('PHYSICAL', 'DIGITAL', 'SUBSCRIPTION') NOT NULL,
    base_price    DECIMAL(12,2) NOT NULL,          -- for subscriptions this is the MONTHLY price
    weight_kg     DECIMAL(8,3)  NULL,              -- PHYSICAL only
    stock         INT           NULL,              -- PHYSICAL only
    file_size_mb  DECIMAL(10,2) NULL,              -- DIGITAL only
    billing_cycle ENUM('MONTHLY', 'QUARTERLY', 'YEARLY') NULL,  -- SUBSCRIPTION only
    PRIMARY KEY (id),
    CONSTRAINT chk_products_price CHECK (base_price >= 0),
    CONSTRAINT chk_products_stock CHECK (stock IS NULL OR stock >= 0),
    CONSTRAINT chk_products_category_fields CHECK (
        (category = 'PHYSICAL'     AND weight_kg IS NOT NULL AND stock IS NOT NULL)
     OR (category = 'DIGITAL'      AND file_size_mb IS NOT NULL)
     OR (category = 'SUBSCRIPTION' AND billing_cycle IS NOT NULL))
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS orders (
    id             VARCHAR(20)   NOT NULL,          -- e.g. ORD-1001
    customer_id    VARCHAR(20)   NOT NULL,
    subtotal       DECIMAL(12,2) NOT NULL,
    discount       DECIMAL(12,2) NOT NULL DEFAULT 0,
    discount_label VARCHAR(100)  NOT NULL,
    delivery_type  ENUM('STANDARD', 'EXPRESS') NULL, -- NULL = digital-only order, no delivery
    delivery_fee   DECIMAL(12,2) NOT NULL DEFAULT 0,
    payment_type   ENUM('MPESA', 'CARD') NOT NULL,
    payment_ref    VARCHAR(30)   NOT NULL,
    status         ENUM('PENDING', 'PAID', 'SHIPPED', 'DELIVERED') NOT NULL,
    total          DECIMAL(12,2) NOT NULL,
    placed_at      DATETIME      NOT NULL,
    PRIMARY KEY (id),
    KEY idx_orders_customer (customer_id),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers (id)
) ENGINE = InnoDB;

-- unit_price is the price at the time of purchase (a product's price may change later)
CREATE TABLE IF NOT EXISTS order_items (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    order_id   VARCHAR(20)   NOT NULL,
    product_id VARCHAR(20)   NOT NULL,
    quantity   INT           NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    line_total DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_order_product (order_id, product_id),
    KEY idx_items_product (product_id),
    CONSTRAINT chk_items_quantity CHECK (quantity > 0),
    CONSTRAINT fk_items_order   FOREIGN KEY (order_id)   REFERENCES orders (id),
    CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES products (id)
) ENGINE = InnoDB;
