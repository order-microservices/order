create table event
(
    event_id     VARCHAR(36)  NOT NULL,
    aggregate_id VARCHAR(36)  NOT NULL,
    type         VARCHAR(128) NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT event_id_created_at_pkey PRIMARY KEY (event_id)
);

CREATE INDEX event_created_at_idx ON event(created_at);

-- TODO: add retention policy