CREATE TABLE inventory_outbox_events (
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

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

    retry_count INTEGER NOT NULL DEFAULT 0,

    last_error TEXT,

    next_attempt_at TIMESTAMP WITH TIME ZONE,

    processing_started_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT chk_inventory_outbox_event_version
        CHECK (event_version > 0),

    CONSTRAINT chk_inventory_outbox_retry_count
        CHECK (retry_count >= 0),

    CONSTRAINT chk_inventory_outbox_status
        CHECK (
            status IN (
                'PENDING',
                'PROCESSING',
                'PUBLISHED',
                'FAILED'
            )
        )
);

CREATE INDEX idx_inventory_outbox_retry
ON inventory_outbox_events (
    status,
    next_attempt_at,
    created_at
);

CREATE INDEX idx_inventory_outbox_processing
ON inventory_outbox_events (
    status,
    processing_started_at
);