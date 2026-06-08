CREATE EXTENSION IF NOT EXISTS pg_partman SCHEMA partman;

SELECT partman.create_parent(
               p_parent_table := 'order_schema.orders',
               p_control := 'created_at',
               p_type := 'range',
               p_interval := '1 day',
               p_premake := 3,
               p_start_partition := now()::text,
               p_template_table := 'order_schema.orders'
           );
