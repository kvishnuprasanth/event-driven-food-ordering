-- Source of truth for payments. Redis and Kafka hold copies; this survives everything.

CREATE TABLE payments (
    payment_key        VARCHAR(64)  PRIMARY KEY,
    idempotency_key    VARCHAR(128) NOT NULL,
    order_id           VARCHAR(64)  NOT NULL,
    customer_id        VARCHAR(64)  NOT NULL,
    amount_paise       BIGINT       NOT NULL CHECK (amount_paise > 0),
    currency           VARCHAR(3)   NOT NULL,
    status             VARCHAR(32)  NOT NULL,
    gateway_order_id   VARCHAR(64),
    gateway_payment_id VARCHAR(64),
    created_at         TIMESTAMPTZ  NOT NULL,
    updated_at         TIMESTAMPTZ  NOT NULL,
    version            BIGINT       NOT NULL,
    CONSTRAINT payments_idempotency_key_uq UNIQUE (idempotency_key),
    CONSTRAINT payments_gateway_order_id_uq UNIQUE (gateway_order_id)
);
-- At most one successful payment per order, enforced by the database itself
CREATE UNIQUE INDEX payments_one_success_per_order
    ON payments (order_id) WHERE status IN ('SUCCESS', 'REFUNDED');
-- Recovery job scans non-terminal payments by age
CREATE INDEX payments_open_by_updated_at
    ON payments (updated_at) WHERE status IN ('INITIATED', 'GATEWAY_CREATED');

-- Append-only audit trail of every state change
CREATE TABLE payment_ledger (
    id          BIGSERIAL    PRIMARY KEY,
    payment_key VARCHAR(64)  NOT NULL REFERENCES payments (payment_key),
    from_status VARCHAR(32),
    to_status   VARCHAR(32)  NOT NULL,
    source      VARCHAR(16)  NOT NULL,
    detail      VARCHAR(512),
    created_at  TIMESTAMPTZ  NOT NULL
);
CREATE INDEX payment_ledger_payment_key_idx ON payment_ledger (payment_key);

-- Transactional outbox: written in the same transaction as the state change,
-- relayed to Kafka afterwards, so an event can never be lost between DB and broker
CREATE TABLE outbox_events (
    id            BIGSERIAL    PRIMARY KEY,
    topic         VARCHAR(128) NOT NULL,
    message_key   VARCHAR(64)  NOT NULL,
    payload       TEXT         NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    published_at  TIMESTAMPTZ
);
CREATE INDEX outbox_events_unpublished_idx ON outbox_events (id) WHERE published_at IS NULL;

-- Gateway webhooks are retried for hours; the event id makes processing exactly-once
CREATE TABLE webhook_events (
    event_id    VARCHAR(128) PRIMARY KEY,
    event_type  VARCHAR(64)  NOT NULL,
    received_at TIMESTAMPTZ  NOT NULL
);
