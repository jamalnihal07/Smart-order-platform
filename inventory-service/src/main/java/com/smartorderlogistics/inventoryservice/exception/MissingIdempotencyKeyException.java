package com.smartorderlogistics.inventoryservice.exception;

public class MissingIdempotencyKeyException
        extends RuntimeException {

    public MissingIdempotencyKeyException(String message) {
        super(message);
    }
}