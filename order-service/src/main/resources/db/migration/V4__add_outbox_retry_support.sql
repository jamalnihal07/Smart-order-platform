ALTER TABLE outbox_events
ADD COLUMN next_attempt_at TIMESTAMP WITH TIME ZONE;

UPDATE outbox_events
SET next_attempt_at = created_at
WHERE status = 'PENDING';

CREATE INDEX idx_outbox_events_pending_retry
ON outbox_events (status, next_attempt_at, created_at);