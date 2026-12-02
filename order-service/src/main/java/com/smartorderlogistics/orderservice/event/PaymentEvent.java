package com.smartorderlogistics.orderservice.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentEvent(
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

    public static final String PAYMENT_INITIATED =
            "PaymentInitiated";

    public static final String PAYMENT_COMPLETED =
            "PaymentCompleted";

    public static final String PAYMENT_FAILED =
            "PaymentFailed";

    public record Payload(
            UUID customerId,
            BigDecimal amount,
            String currency,
            String paymentMethod,
            String providerPaymentId,
            String failureCode,
            String failureReason
    ) {
    }
}