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

    next_attempt_at TIMESTAMP WITH TIME ZONE,

    processing_started_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT chk_payment_outbox_event_version
        CHECK (event_version > 0),

    CONSTRAINT chk_payment_outbox_retry_count
        CHECK (retry_count >= 0),

    CONSTRAINT chk_payment_outbox_status
        CHECK (
            status IN (
                'PENDING',
                'PROCESSING',
                'PUBLISHED',
                'FAILED'
            )
        ),

    CONSTRAINT chk_payment_outbox_processing_state
        CHECK (
            (
                status = 'PROCESSING'
                AND processing_started_at IS NOT NULL
            )
            OR
            (
                status <> 'PROCESSING'
            )
        )
);

CREATE INDEX idx_payment_outbox_status_created_at
ON outbox_events (
    status,
    created_at
);

CREATE INDEX idx_payment_outbox_pending_retry
ON outbox_events (
    status,
    next_attempt_at,
    created_at
);

CREATE INDEX idx_payment_outbox_processing_started
ON outbox_events (
    status,
    processing_started_at
);

CREATE INDEX idx_payment_outbox_aggregate
ON outbox_events (
    aggregate_type,
    aggregate_id
);