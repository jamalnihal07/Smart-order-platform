CREATE TABLE inventory_movements (
    id UUID PRIMARY KEY,

    inventory_id UUID NOT NULL,

    movement_type VARCHAR(30) NOT NULL,

    quantity BIGINT NOT NULL,

    before_total_quantity BIGINT NOT NULL,

    after_total_quantity BIGINT NOT NULL,

    before_reserved_quantity BIGINT NOT NULL,

    after_reserved_quantity BIGINT NOT NULL,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_inventory_movements_inventory
        FOREIGN KEY (inventory_id)
        REFERENCES inventories (id),

    CONSTRAINT chk_inventory_movements_quantity_positive
        CHECK (quantity > 0),

    CONSTRAINT chk_inventory_movements_before_total_non_negative
        CHECK (before_total_quantity >= 0),

    CONSTRAINT chk_inventory_movements_after_total_non_negative
        CHECK (after_total_quantity >= 0),

    CONSTRAINT chk_inventory_movements_before_reserved_non_negative
        CHECK (before_reserved_quantity >= 0),

    CONSTRAINT chk_inventory_movements_after_reserved_non_negative
        CHECK (after_reserved_quantity >= 0),

    CONSTRAINT chk_inventory_movements_before_reserved_valid
        CHECK (before_reserved_quantity <= before_total_quantity),

    CONSTRAINT chk_inventory_movements_after_reserved_valid
        CHECK (after_reserved_quantity <= after_total_quantity),

    CONSTRAINT chk_inventory_movements_type
        CHECK (
            movement_type IN (
                'STOCK_ADDED',
                'STOCK_RESERVED',
                'STOCK_RELEASED',
                'STOCK_CONSUMED',
                'STOCK_ADJUSTED'
            )
        )
);

CREATE INDEX idx_inventory_movements_inventory_id
    ON inventory_movements (inventory_id);

CREATE INDEX idx_inventory_movements_created_at
    ON inventory_movements (created_at);