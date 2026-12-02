package com.smartorderlogistics.inventoryservice.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InventoryReservationEvent(
        UUID eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String source,
        String correlationId,
        UUID orderId,
        Payload payload
) {

    public static final String INVENTORY_RESERVED =
            "InventoryReserved";

    public static final String INVENTORY_RESERVATION_FAILED =
            "InventoryReservationFailed";

    public static final int CURRENT_VERSION = 1;

    public static final String SOURCE =
            "inventory-service";

    public record Payload(
            List<Item> items,
            String failureCode,
            String failureReason
    ) {
    }

    public record Item(
            UUID productId,
            Integer quantity
    ) {
    }
}