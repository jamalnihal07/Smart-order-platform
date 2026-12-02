package com.smartorderlogistics.inventoryservice.exception;

import java.util.UUID;

public class InventoryInactiveException extends RuntimeException {

    public InventoryInactiveException(UUID productId) {
        super("Inventory is inactive for product: " + productId);
    }
}