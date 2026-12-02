CREATE TABLE shipment_tracking_events (
    id UUID PRIMARY KEY,

    shipment_id UUID NOT NULL,

    status VARCHAR(30) NOT NULL,

    description VARCHAR(500),

    location VARCHAR(255),

    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_tracking_events_shipment_id
    ON shipment_tracking_events (shipment_id);

CREATE INDEX idx_tracking_events_shipment_occurred_at
    ON shipment_tracking_events (shipment_id, occurred_at);