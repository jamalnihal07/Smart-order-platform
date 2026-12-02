package com.smartorderlogistics.orderservice.exception;

import java.util.UUID;

public class DuplicateOrderItemException extends RuntimeException {

    public DuplicateOrderItemException(UUID productId) {
        super("Product already exists in the order: " + productId);
    }
}