package com.smartorderlogistics.paymentservice.event;

import java.time.Instant;
import java.util.UUID;

public record PaymentRefundRequestedEvent(
        UUID eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String source,
        String correlationId,
        UUID paymentId,
        UUID orderId,
        String reason
) {

    public static final String EVENT_TYPE =
            "PaymentRefundRequested";

    public static final int CURRENT_VERSION = 1;

    public static final String SOURCE =
            "order-service";
}