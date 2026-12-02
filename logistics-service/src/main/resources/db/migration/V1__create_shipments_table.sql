CREATE TABLE shipments (
    id UUID PRIMARY KEY,

    order_id UUID NOT NULL,

    tracking_number VARCHAR(100) NOT NULL,

    status VARCHAR(30) NOT NULL,

    carrier_name VARCHAR(150),

    pickup_address TEXT NOT NULL,

    delivery_address TEXT NOT NULL,

    estimated_delivery_at TIMESTAMP WITH TIME ZONE,

    picked_up_at TIMESTAMP WITH TIME ZONE,

    delivered_at TIMESTAMP WITH TIME ZONE,

    version BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_shipments_order_id
        UNIQUE (order_id),

    CONSTRAINT uk_shipments_tracking_number
        UNIQUE (tracking_number),

    CONSTRAINT chk_shipments_version
        CHECK (version >= 0)
);

CREATE INDEX idx_shipments_status
    ON shipments (status);