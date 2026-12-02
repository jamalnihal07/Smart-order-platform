package com.smartorderlogistics.inventoryservice.exception;

import java.util.UUID;

public class InvalidStockAdjustmentException extends RuntimeException {

    public InvalidStockAdjustmentException(
            UUID productId,
            long requestedTotalQuantity,
            long reservedQuantity) {

        super(
                "Invalid stock adjustment for product: " + productId
                        + ". Requested total quantity: " + requestedTotalQuantity
                        + ", Reserved quantity: " + reservedQuantity
        );
    }
}