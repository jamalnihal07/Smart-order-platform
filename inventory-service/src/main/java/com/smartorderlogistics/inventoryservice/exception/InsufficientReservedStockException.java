package com.smartorderlogistics.inventoryservice.exception;

import java.util.UUID;

public class InsufficientReservedStockException extends RuntimeException {

    public InsufficientReservedStockException(
            UUID productId,
            long requestedQuantity,
            long reservedQuantity) {

        super(
                "Cannot release reserved stock for product: " + productId
                        + ". Requested release: " + requestedQuantity
                        + ", Reserved quantity: " + reservedQuantity
        );
    }
}