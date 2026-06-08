create table orders
(
    id         VARCHAR(36) NOT NULL,
    user_id    VARCHAR(36) NOT NULL,
    status     VARCHAR(128),
    amount     DOUBLE PRECISION,
    currency   VARCHAR(3),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT id_created_at_pkey PRIMARY KEY (id, created_at)
) PARTITION BY RANGE (created_at);