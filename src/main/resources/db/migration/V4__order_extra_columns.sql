ALTER TABLE orders
    ADD COLUMN restaurant_id varchar(36);

create table order_dish
(
    order_id   VARCHAR(36) NOT NULL,
    dish_id    VARCHAR(36) NOT NULL,
    quantity   INT DEFAULT 1 CHECK ( quantity > 0 ),
    amount     NUMERIC(12, 2) NOT NULL,
    currency   VARCHAR(3) NOT NULL CHECK ( char_length(currency) = 3 ),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT id_order_dish_created_at_pkey PRIMARY KEY (order_id, dish_id, created_at)
) PARTITION BY RANGE (created_at);

SELECT partman.create_parent(
               p_parent_table := 'order_schema.order_dish',
               p_control := 'created_at',
               p_type := 'range',
               p_interval := '1 month',
               p_premake := 3,
               p_start_partition := now()::text,
               p_template_table := 'order_schema.order_dish'
           );
