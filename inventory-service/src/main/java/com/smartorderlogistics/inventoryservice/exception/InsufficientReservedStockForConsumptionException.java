package com.smartorderlogistics.inventoryservice.exception;

import java.util.UUID;

public class InsufficientReservedStockForConsumptionException
        extends RuntimeException {

    public InsufficientReservedStockForConsumptionException(
            UUID productId,
            long requestedQuantity,
            long reservedQuantity) {

        super(
                "Cannot consume reserved stock for product: " + productId
                        + ". Requested consumption: " + requestedQuantity
                        + ", Reserved quantity: " + reservedQuantity
        );
    }
}