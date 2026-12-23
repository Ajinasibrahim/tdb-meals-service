--liquibase formatted sql

--changeset tdb:005-add-order-cancelled-at
-- Existing orders rows keep cancelled_at = NULL (not cancelled).
ALTER TABLE orders
    ADD COLUMN cancelled_at TIMESTAMP WITH TIME ZONE NULL;
