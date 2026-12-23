--liquibase formatted sql

--changeset tdb:001-create-centres-and-meals
CREATE TABLE centres (
    id UUID NOT NULL,
    code VARCHAR(32) NOT NULL,
    name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_centres PRIMARY KEY (id),
    CONSTRAINT uq_centres_code UNIQUE (code)
);

CREATE TABLE meal_types (
    id UUID NOT NULL,
    centre_id UUID NOT NULL,
    name VARCHAR(100) NOT NULL,
    price DECIMAL(12, 2) NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_meal_types PRIMARY KEY (id),
    CONSTRAINT fk_meal_types_centre FOREIGN KEY (centre_id) REFERENCES centres (id),
    CONSTRAINT uq_meal_types_centre_name UNIQUE (centre_id, name),
    CONSTRAINT chk_meal_types_price_positive CHECK (price > 0)
);
