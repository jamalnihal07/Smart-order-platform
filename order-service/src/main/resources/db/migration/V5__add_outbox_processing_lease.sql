ALTER TABLE outbox_events
ADD COLUMN processing_started_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE outbox_events
ADD CONSTRAINT chk_outbox_processing_state
CHECK (
    (status = 'PROCESSING' AND processing_started_at IS NOT NULL)
    OR
    (status <> 'PROCESSING')
);

CREATE INDEX idx_outbox_events_processing_started
ON outbox_events (status, processing_started_at);