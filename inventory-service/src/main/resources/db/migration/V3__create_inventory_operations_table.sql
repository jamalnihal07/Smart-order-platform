CREATE TABLE inventory_operations (
    id UUID PRIMARY KEY,
    idempotency_key VARCHAR(100) NOT NULL,
    operation_type VARCHAR(50) NOT NULL,
    product_id UUID NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    status VARCHAR(20) NOT NULL,
    response_data TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP WITH TIME ZONE,

    CONSTRAINT uk_inventory_operations_idempotency_key
        UNIQUE (idempotency_key),

    CONSTRAINT chk_inventory_operations_operation_type
        CHECK (
            operation_type IN (
                'ADD_STOCK',
                'RESERVE_STOCK',
                'RELEASE_STOCK',
                'CONSUME_STOCK',
                'ADJUST_STOCK'
            )
        ),

    CONSTRAINT chk_inventory_operations_status
        CHECK (
            status IN (
                'PROCESSING',
                'COMPLETED'
            )
        )
);

CREATE INDEX idx_inventory_operations_product_id
    ON inventory_operations (product_id);

CREATE INDEX idx_inventory_operations_created_at
    ON inventory_operations (created_at);