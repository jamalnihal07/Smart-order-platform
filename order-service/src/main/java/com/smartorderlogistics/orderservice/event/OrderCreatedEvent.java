package com.smartorderlogistics.orderservice.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderCreatedEvent(
        UUID eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String source,
        String correlationId,
        UUID orderId,
        Payload payload
) {

    public static final String EVENT_TYPE = "OrderCreated";

    public static final int CURRENT_VERSION = 3;

    public static final String SOURCE = "order-service";

    public record Payload(
            UUID customerId,
            BigDecimal totalAmount,
            String currency,
            String paymentMethod,
            List<Item> items
    ) {
    }

    public record Item(
            UUID productId,
            Integer quantity
    ) {
    }
}