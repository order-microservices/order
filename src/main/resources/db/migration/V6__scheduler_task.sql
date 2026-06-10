CREATE TABLE IF NOT EXISTS task (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    type VARCHAR(255),
    shift BIGINT NOT NULL DEFAULT 0,
    execute_at BIGINT NOT NULL,
    json_data BYTEA NOT NULL,
    locked_until BIGINT DEFAULT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'NEW',
    created_at BIGINT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_status_execute_at ON task (execute_at) WHERE status IN ('NEW', 'FAILED');
CREATE INDEX IF NOT EXISTS idx_task_processing_locked_until ON task (locked_until) WHERE status = 'PROCESSING';
