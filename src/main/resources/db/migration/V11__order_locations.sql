ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS pickup_location_lat DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS pickup_location_lon DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS delivery_location_lat DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS delivery_location_lon DOUBLE PRECISION;

UPDATE orders
SET pickup_location_lat = COALESCE(pickup_location_lat, 0),
    pickup_location_lon = COALESCE(pickup_location_lon, 0),
    delivery_location_lat = COALESCE(delivery_location_lat, 0),
    delivery_location_lon = COALESCE(delivery_location_lon, 0)
WHERE pickup_location_lat IS NULL
   OR pickup_location_lon IS NULL
   OR delivery_location_lat IS NULL
   OR delivery_location_lon IS NULL;

ALTER TABLE orders
    ALTER COLUMN pickup_location_lat SET NOT NULL,
    ALTER COLUMN pickup_location_lon SET NOT NULL,
    ALTER COLUMN delivery_location_lat SET NOT NULL,
    ALTER COLUMN delivery_location_lon SET NOT NULL;
