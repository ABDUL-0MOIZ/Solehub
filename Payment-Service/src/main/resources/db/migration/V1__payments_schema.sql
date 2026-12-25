CREATE TABLE payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,
    customer_email VARCHAR(320) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    idempotency_key VARCHAR(100) NOT NULL,
    status VARCHAR(24) NOT NULL,
    provider_reference VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_payment_customer_idempotency UNIQUE (customer_email, idempotency_key)
);
CREATE INDEX ix_payments_order_id ON payments(order_id);
CREATE INDEX ix_payments_customer_created ON payments(customer_email, created_at DESC);
