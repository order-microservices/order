create table order_status_chain
(
    id         UUID        NOT NULL DEFAULT gen_random_uuid(),
    order_id   VARCHAR(36) NOT NULL,
    status     VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT osc_order_id_created_at_pkey PRIMARY KEY (order_id, created_at)
) PARTITION BY RANGE (created_at);


SELECT partman.create_parent(
               p_parent_table := 'order_schema.order_status_chain',
               p_control := 'created_at',
               p_type := 'range',
               p_interval := '1 month',
               p_premake := 3,
               p_start_partition := now()::text,
               p_template_table := 'order_schema.order_status_chain'
       );
