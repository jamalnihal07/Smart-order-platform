package com.smartorderlogistics.paymentservice.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentFailedEvent(

        UUID eventId,

        String eventType,

        int eventVersion,

        Instant occurredAt,

        String source,

        String correlationId,

        UUID paymentId,

        UUID orderId,

        Payload payload
) {

    public static final String EVENT_TYPE = "PaymentFailed";

    public static final int CURRENT_VERSION = 1;

    public static final String SOURCE = "payment-service";

    public record Payload(

            UUID customerId,

            BigDecimal amount,

            String currency,

            String paymentMethod,

            String transactionReference,

            String failureCode,

            String failureReason

    ) {
    }
}