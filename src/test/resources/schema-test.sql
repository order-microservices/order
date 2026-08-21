CREATE TABLE orders (
    id VARCHAR(36) PRIMARY KEY,
    user_id VARCHAR(36) NOT NULL,
    status VARCHAR(128),
    amount DOUBLE PRECISION,
    currency VARCHAR(3),
    restaurant_id VARCHAR(36),
    pickup_location_lat DOUBLE PRECISION NOT NULL,
    pickup_location_lon DOUBLE PRECISION NOT NULL,
    delivery_location_lat DOUBLE PRECISION NOT NULL,
    delivery_location_lon DOUBLE PRECISION NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    order_courier_id UUID,
    times_courier_assigned INT NOT NULL DEFAULT 0,
    is_cancelling BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE task (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    type VARCHAR(255),
    shift BIGINT NOT NULL DEFAULT 0,
    execute_at BIGINT NOT NULL,
    json_data BYTEA NOT NULL,
    locked_until BIGINT DEFAULT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'NEW',
    retries INT NOT NULL DEFAULT 0,
    created_at BIGINT NOT NULL
);

CREATE INDEX idx_status_execute_at
    ON task (execute_at)
    WHERE status IN ('NEW', 'FAILED');

CREATE INDEX idx_task_processing_locked_until
    ON task (locked_until)
    WHERE status = 'PROCESSING';
