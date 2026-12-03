CREATE TABLE processed_kafka_events
(
    id BIGSERIAL PRIMARY KEY,
    consumer_name VARCHAR(100) NOT NULL,
    event_id VARCHAR(150) NOT NULL,
    topic VARCHAR(150) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_processed_consumer_event unique (consumer_name, event_id)
);

    CREATE INDEX idx_processed_kafka_events_processed_at
        ON processed_kafka_events (processed_at);