CREATE TABLE inventories (
    id UUID PRIMARY KEY,

    product_id UUID NOT NULL,

    total_quantity BIGINT NOT NULL DEFAULT 0,

    reserved_quantity BIGINT NOT NULL DEFAULT 0,

    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

    version BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_inventories_product_id
        UNIQUE (product_id),

    CONSTRAINT chk_inventories_total_quantity_non_negative
        CHECK (total_quantity >= 0),

    CONSTRAINT chk_inventories_reserved_quantity_non_negative
        CHECK (reserved_quantity >= 0),

    CONSTRAINT chk_inventories_reserved_not_greater_than_total
        CHECK (reserved_quantity <= total_quantity),

    CONSTRAINT chk_inventories_status
        CHECK (status IN ('ACTIVE', 'INACTIVE')),

    CONSTRAINT chk_inventories_version_non_negative
        CHECK (version >= 0)
);

CREATE INDEX idx_inventories_status
    ON inventories (status);