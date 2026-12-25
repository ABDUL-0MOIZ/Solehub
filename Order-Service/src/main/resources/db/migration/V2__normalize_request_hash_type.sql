-- V1 uses CHAR(64), while the JPA entity maps a variable-length VARCHAR column.
-- This follow-up migration keeps Hibernate validation aligned without rewriting V1.
ALTER TABLE customer_orders
    ALTER COLUMN request_hash TYPE VARCHAR(64);
