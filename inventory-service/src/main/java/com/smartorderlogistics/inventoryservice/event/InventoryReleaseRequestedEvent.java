package com.smartorderlogistics.inventoryservice.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record InventoryReleaseRequestedEvent(
        UUID eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String source,
        String correlationId,
        UUID orderId,
        List<Item> items,
        String reason
) {

    public static final String EVENT_TYPE =
            "InventoryReleaseRequested";

    public static final int CURRENT_VERSION = 1;

    public static final String SOURCE =
            "order-service";

    public record Item(
            UUID productId,
            Integer quantity
    ) {
    }
}