ALTER TABLE orders
ADD COLUMN inventory_reservation_status VARCHAR(20)
NOT NULL DEFAULT 'PENDING';

ALTER TABLE orders
ADD CONSTRAINT chk_orders_inventory_reservation_status
CHECK (
    inventory_reservation_status IN (
        'PENDING',
        'RESERVED',
        'FAILED'
    )
);

CREATE INDEX idx_orders_inventory_reservation_status
ON orders (inventory_reservation_status);