package com.smartorderlogistics.inventoryservice.exception;

import java.util.UUID;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(
            UUID productId,
            long requestedQuantity,
            long availableQuantity) {

        super(
                "Insufficient stock for product: " + productId
                        + ". Requested: " + requestedQuantity
                        + ", Available: " + availableQuantity
        );
    }
}