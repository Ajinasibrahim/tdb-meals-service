--liquibase formatted sql

--changeset tdb:003-add-order-search-indexes
CREATE INDEX idx_orders_centre_sort
    ON orders (centre_id, placed_at DESC, id DESC);

CREATE INDEX idx_orders_centre_date_status_sort
    ON orders (centre_id, meal_date, status, placed_at DESC, id DESC);

CREATE INDEX idx_orders_centre_phone_sort
    ON orders (centre_id, pilgrim_phone, placed_at DESC, id DESC);

CREATE INDEX idx_orders_centre_placed_ist_status
    ON orders (centre_id, placed_date_ist, status);
