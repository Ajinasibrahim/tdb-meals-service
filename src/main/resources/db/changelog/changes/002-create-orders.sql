--liquibase formatted sql

--changeset tdb:002-create-orders
CREATE TABLE orders (
    id UUID NOT NULL,
    centre_id UUID NOT NULL,
    pilgrim_name VARCHAR(100) NOT NULL,
    pilgrim_phone VARCHAR(16) NOT NULL,
    dining_hall VARCHAR(100) NOT NULL,
    meal_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    placed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    placed_date_ist DATE NOT NULL,
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT fk_orders_centre FOREIGN KEY (centre_id) REFERENCES centres (id),
    CONSTRAINT uq_orders_idempotency_key UNIQUE (idempotency_key),
    CONSTRAINT chk_orders_status CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    CONSTRAINT chk_orders_total_positive CHECK (total_amount > 0)
);

CREATE TABLE order_items (
    id UUID NOT NULL,
    order_id UUID NOT NULL,
    meal_type_id UUID NOT NULL,
    meal_type_name VARCHAR(100) NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    quantity INT NOT NULL,
    line_total DECIMAL(12, 2) NOT NULL,
    CONSTRAINT pk_order_items PRIMARY KEY (id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_items_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types (id),
    CONSTRAINT uq_order_items_order_meal_type UNIQUE (order_id, meal_type_id),
    CONSTRAINT chk_order_items_unit_price_positive CHECK (unit_price > 0),
    CONSTRAINT chk_order_items_quantity_range CHECK (quantity BETWEEN 1 AND 100),
    CONSTRAINT chk_order_items_line_total_positive CHECK (line_total > 0)
);
