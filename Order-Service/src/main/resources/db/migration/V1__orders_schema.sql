CREATE TABLE customer_orders (
    id UUID PRIMARY KEY,
    customer_email VARCHAR(254) NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    request_hash CHAR(64) NOT NULL,
    status VARCHAR(30) NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL CHECK (total_amount >= 0),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_order_customer_idempotency UNIQUE (customer_email, idempotency_key)
);
CREATE INDEX idx_customer_orders_customer_created ON customer_orders(customer_email, created_at DESC);
CREATE INDEX idx_customer_orders_status_created ON customer_orders(status, created_at DESC);

CREATE TABLE order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    variant_id UUID NOT NULL,
    warehouse_code VARCHAR(40) NOT NULL,
    reservation_reference VARCHAR(100) NOT NULL,
    inventory_reservation_id UUID,
    sku VARCHAR(80) NOT NULL,
    size VARCHAR(20) NOT NULL,
    color VARCHAR(50) NOT NULL,
    unit_price NUMERIC(12, 2) NOT NULL CHECK (unit_price > 0),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    line_total NUMERIC(12, 2) NOT NULL CHECK (line_total > 0),
    CONSTRAINT uq_order_variant_warehouse UNIQUE (order_id, variant_id, warehouse_code),
    CONSTRAINT uq_order_reservation_reference UNIQUE (reservation_reference)
);
CREATE INDEX idx_order_items_inventory_reservation ON order_items(inventory_reservation_id);
