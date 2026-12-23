--liquibase formatted sql

--changeset tdb:004-add-daily-limits
-- Existing meal_types rows keep daily_limit = NULL (unlimited).
ALTER TABLE meal_types
    ADD COLUMN daily_limit INT NULL;

ALTER TABLE meal_types
    ADD CONSTRAINT chk_meal_types_daily_limit_positive
    CHECK (daily_limit IS NULL OR daily_limit BETWEEN 1 AND 100000);

CREATE TABLE daily_meal_quotas (
    meal_type_id UUID NOT NULL,
    meal_date DATE NOT NULL,
    booked_qty INT NOT NULL,
    CONSTRAINT pk_daily_meal_quotas PRIMARY KEY (meal_type_id, meal_date),
    CONSTRAINT fk_daily_meal_quotas_meal_type FOREIGN KEY (meal_type_id) REFERENCES meal_types (id),
    CONSTRAINT chk_daily_meal_quotas_booked_non_negative CHECK (booked_qty >= 0)
);
