CREATE TABLE processed_events (
    id UUID PRIMARY KEY,

    event_id UUID NOT NULL,

    event_type VARCHAR(100) NOT NULL,

    aggregate_id UUID,

    processed_at TIMESTAMP WITH TIME ZONE NOT NULL,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_processed_events_event_id
        UNIQUE (event_id)
);

CREATE INDEX idx_processed_events_event_type
ON processed_events (
    event_type
);

CREATE INDEX idx_processed_events_aggregate_id
ON processed_events (
    aggregate_id
);