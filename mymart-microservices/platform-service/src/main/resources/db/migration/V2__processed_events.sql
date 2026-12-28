-- Tracks processed Kafka event IDs so consumers are idempotent:
-- a redelivered or replayed event is skipped instead of being handled twice
-- (e.g. duplicate emails or duplicate in-app notifications).
CREATE TABLE processed_events (
    event_id VARCHAR(64) PRIMARY KEY,
    topic VARCHAR(100) NOT NULL,
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_processed_events_processed_at (processed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
