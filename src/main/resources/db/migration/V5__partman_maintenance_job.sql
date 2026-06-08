CREATE EXTENSION IF NOT EXISTS pg_cron;

DO
$$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM cron.job WHERE jobname = 'partman-maintenance') THEN
        PERFORM cron.schedule(
                'partman-maintenance',
                '0 * * * *',
                'SELECT partman.run_maintenance();'
                );
    END IF;
END;
$$;
