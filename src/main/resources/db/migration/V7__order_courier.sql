ALTER TABLE orders
    ADD COLUMN order_courier_id UUID,
    ADD COLUMN times_courier_assigned INT NOT NULL DEFAULT 0;

create table order_courier
(
    id         UUID        NOT NULL DEFAULT gen_random_uuid(),
    order_id   VARCHAR(36) NOT NULL,
    courier_id VARCHAR(36) NOT NULL,
    assigned   BOOLEAN     NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT order_courier_pkey PRIMARY KEY (id)
);

CREATE INDEX order_courier_order_id_idx ON order_courier (order_id);
