CREATE TABLE payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL,

    amount NUMERIC(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,

    payment_method VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    provider VARCHAR(30) NOT NULL,

    provider_payment_id VARCHAR(255),
    idempotency_key VARCHAR(255) NOT NULL,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT chk_payments_amount_positive
        CHECK (amount > 0),

    CONSTRAINT chk_payments_currency_format
        CHECK (currency = UPPER(currency)),

    CONSTRAINT uq_payments_idempotency_key
        UNIQUE (idempotency_key)
);

CREATE INDEX idx_payments_order_id
    ON payments (order_id);

CREATE INDEX idx_payments_status
    ON payments (status);

CREATE INDEX idx_payments_provider_payment_id
    ON payments (provider_payment_id);