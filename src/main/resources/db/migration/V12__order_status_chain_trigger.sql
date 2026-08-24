CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

CREATE OR REPLACE FUNCTION insert_osc()
    RETURNS trigger
    LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'INSERT' OR NEW.status IS DISTINCT FROM OLD.status THEN

        INSERT INTO order_status_chain(id, order_id, status, created_at)
        VALUES (uuid_generate_v4(), NEW.id, NEW.status, now());

    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER osc_insert_on_order_status_change
    AFTER INSERT OR UPDATE OF status ON orders
    FOR EACH ROW
EXECUTE FUNCTION insert_osc();