CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,

    event_id UUID NOT NULL UNIQUE,

    event_type VARCHAR(100) NOT NULL,

    event_version INTEGER NOT NULL,

    aggregate_type VARCHAR(100) NOT NULL,

    aggregate_id UUID NOT NULL,

    payload JSONB NOT NULL,

    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    published_at TIMESTAMP WITH TIME ZONE,

    status VARCHAR(20) NOT NULL
        DEFAULT 'PENDING',

    retry_count INTEGER NOT NULL
        DEFAULT 0,

    last_error TEXT,

    CONSTRAINT chk_outbox_event_version
        CHECK (event_version > 0),

    CONSTRAINT chk_outbox_retry_count
        CHECK (retry_count >= 0),

    CONSTRAINT chk_outbox_status
        CHECK (status IN ('PENDING', 'PUBLISHED', 'FAILED'))
);

CREATE INDEX idx_outbox_events_status_created_at
ON outbox_events (status, created_at);