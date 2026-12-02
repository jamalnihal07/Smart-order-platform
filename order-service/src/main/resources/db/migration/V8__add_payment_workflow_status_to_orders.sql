ALTER TABLE orders
ADD COLUMN payment_workflow_status VARCHAR(20)
NOT NULL DEFAULT 'PENDING';

ALTER TABLE orders
ADD CONSTRAINT chk_orders_payment_workflow_status
CHECK (
    payment_workflow_status IN (
        'PENDING',
        'COMPLETED',
        'FAILED'
    )
);

CREATE INDEX idx_orders_payment_workflow_status
ON orders (payment_workflow_status);