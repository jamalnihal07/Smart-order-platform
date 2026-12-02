ALTER TABLE payments
    ADD COLUMN failure_code VARCHAR(100);

ALTER TABLE payments
    ADD COLUMN failure_reason VARCHAR(500);