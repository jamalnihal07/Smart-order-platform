CREATE TABLE refunds (
    id UUID PRIMARY KEY,

    payment_id UUID NOT NULL,

    amount NUMERIC(19, 4) NOT NULL,

    currency VARCHAR(3) NOT NULL,

    status VARCHAR(30) NOT NULL,

    provider_refund_id VARCHAR(255),

    idempotency_key VARCHAR(255) NOT NULL,

    reason VARCHAR(50) NOT NULL,

    failure_code VARCHAR(100),

    failure_reason VARCHAR(500),

    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT chk_refunds_amount_positive
        CHECK (amount > 0),

    CONSTRAINT chk_refunds_currency_format
        CHECK (currency = UPPER(currency)),

    CONSTRAINT uq_refunds_idempotency_key
        UNIQUE (idempotency_key)
);

CREATE INDEX idx_refunds_payment_id
    ON refunds (payment_id);

CREATE INDEX idx_refunds_status
    ON refunds (status);

CREATE INDEX idx_refunds_provider_refund_id
    ON refunds (provider_refund_id);