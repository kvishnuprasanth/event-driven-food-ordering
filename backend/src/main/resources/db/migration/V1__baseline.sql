-- Baseline schema matching the JPA entities at the time Flyway was introduced.

CREATE TABLE users (
    id       VARCHAR(255) PRIMARY KEY,
    email    VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role     VARCHAR(255) NOT NULL,
    CONSTRAINT users_email_key UNIQUE (email),
    CONSTRAINT users_role_check CHECK (role IN ('ADMIN', 'CUSTOMER', 'VENDOR'))
);

CREATE TABLE customers (
    id        VARCHAR(255) PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    phone     VARCHAR(255),
    address   VARCHAR(255),
    CONSTRAINT customers_user_fk FOREIGN KEY (id) REFERENCES users (id)
);

CREATE TABLE vendors (
    id            VARCHAR(255) PRIMARY KEY,
    business_name VARCHAR(255) NOT NULL,
    phone         VARCHAR(255),
    address       VARCHAR(255),
    CONSTRAINT vendors_user_fk FOREIGN KEY (id) REFERENCES users (id)
);

CREATE TABLE stores (
    id        VARCHAR(255) PRIMARY KEY,
    name      VARCHAR(255) NOT NULL,
    address   VARCHAR(255),
    phone     VARCHAR(255),
    vendor_id VARCHAR(255) NOT NULL,
    CONSTRAINT stores_vendor_fk FOREIGN KEY (vendor_id) REFERENCES vendors (id)
);
CREATE INDEX stores_vendor_id_idx ON stores (vendor_id);

CREATE TABLE products (
    id          VARCHAR(255) PRIMARY KEY,
    name        VARCHAR(255) NOT NULL,
    description VARCHAR(255),
    price       DOUBLE PRECISION NOT NULL,
    available   BOOLEAN NOT NULL,
    store_id    VARCHAR(255) NOT NULL,
    CONSTRAINT products_store_fk FOREIGN KEY (store_id) REFERENCES stores (id)
);
CREATE INDEX products_store_id_idx ON products (store_id);

CREATE TABLE kitchen_orders (
    order_id      VARCHAR(255) PRIMARY KEY,
    customer_id   VARCHAR(255) NOT NULL,
    restaurant_id VARCHAR(255) NOT NULL,
    total_amount  DOUBLE PRECISION,
    status        VARCHAR(255),
    received_at   TIMESTAMP(6) WITH TIME ZONE,
    accepted_at   TIMESTAMP(6) WITH TIME ZONE
);
CREATE INDEX kitchen_orders_restaurant_id_idx ON kitchen_orders (restaurant_id);
CREATE INDEX kitchen_orders_status_idx ON kitchen_orders (status);

CREATE TABLE kitchen_order_items (
    order_id VARCHAR(255) NOT NULL,
    item     VARCHAR(255),
    CONSTRAINT kitchen_order_items_order_fk FOREIGN KEY (order_id) REFERENCES kitchen_orders (order_id)
);
CREATE INDEX kitchen_order_items_order_id_idx ON kitchen_order_items (order_id);
