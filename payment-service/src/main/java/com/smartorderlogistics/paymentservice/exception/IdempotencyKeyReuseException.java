package com.smartorderlogistics.paymentservice.exception;

public class IdempotencyKeyReuseException extends PaymentException {

    public IdempotencyKeyReuseException(String message) {
        super(message);
    }
}