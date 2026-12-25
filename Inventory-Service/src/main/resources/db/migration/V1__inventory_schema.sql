CREATE TABLE inventory_stock (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL,
    variant_id UUID NOT NULL,
    sku VARCHAR(80) NOT NULL,
    warehouse_code VARCHAR(40) NOT NULL,
    quantity_on_hand INTEGER NOT NULL,
    quantity_reserved INTEGER NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_inventory_variant_warehouse UNIQUE (variant_id, warehouse_code),
    CONSTRAINT ck_inventory_quantities CHECK (
        quantity_on_hand >= 0 AND quantity_reserved >= 0 AND quantity_reserved <= quantity_on_hand
    )
);
CREATE INDEX idx_inventory_product ON inventory_stock(product_id);
CREATE INDEX idx_inventory_sku ON inventory_stock(sku);

CREATE TABLE inventory_reservations (
    id UUID PRIMARY KEY,
    reference_id VARCHAR(100) NOT NULL,
    variant_id UUID NOT NULL,
    warehouse_code VARCHAR(40) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_reservation_reference_variant_warehouse UNIQUE (reference_id, variant_id, warehouse_code)
);
CREATE INDEX idx_reservation_expiry ON inventory_reservations(status, expires_at);

CREATE TABLE inventory_movements (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL,
    variant_id UUID NOT NULL,
    warehouse_code VARCHAR(40) NOT NULL,
    movement_type VARCHAR(30) NOT NULL,
    quantity_delta INTEGER NOT NULL,
    quantity_reserved_delta INTEGER NOT NULL,
    quantity_on_hand_after INTEGER NOT NULL,
    quantity_reserved_after INTEGER NOT NULL,
    reference_id VARCHAR(100),
    reason VARCHAR(250),
    occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_movement_variant_time ON inventory_movements(variant_id, occurred_at);
CREATE INDEX idx_movement_reference ON inventory_movements(reference_id);

CREATE TABLE inventory_outbox (
    id UUID PRIMARY KEY,
    event_type VARCHAR(100) NOT NULL,
    aggregate_id UUID NOT NULL,
    payload TEXT NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);
CREATE INDEX idx_outbox_unpublished ON inventory_outbox(published_at, occurred_at);
