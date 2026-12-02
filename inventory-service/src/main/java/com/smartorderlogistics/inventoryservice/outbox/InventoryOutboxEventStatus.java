package com.smartorderlogistics.inventoryservice.outbox;

public enum InventoryOutboxEventStatus {

    PENDING,

    PROCESSING,

    PUBLISHED,

    FAILED
}