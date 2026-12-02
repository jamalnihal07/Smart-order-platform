package com.smartorderlogistics.paymentservice.outbox;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartorderlogistics.paymentservice.event.PaymentCompletedEvent;
import com.smartorderlogistics.paymentservice.event.PaymentFailedEvent;
import com.smartorderlogistics.paymentservice.event.PaymentInitiatedEvent;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentEventOutboxService {

    private static final String AGGREGATE_TYPE = "Payment";

    private final PaymentOutboxEventRepository outboxRepository;

    private final ObjectMapper objectMapper;

    public PaymentEventOutboxService(
            PaymentOutboxEventRepository outboxRepository,
            ObjectMapper objectMapper
    ) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void recordPaymentInitiated(
            UUID paymentId,
            UUID orderId,
            UUID customerId,
            BigDecimal amount,
            String currency,
            String paymentMethod,
            String transactionReference,
            String correlationId
    ) {

        Instant now = Instant.now();

        PaymentInitiatedEvent event =
                new PaymentInitiatedEvent(
                        UUID.randomUUID(),
                        PaymentInitiatedEvent.EVENT_TYPE,
                        PaymentInitiatedEvent.CURRENT_VERSION,
                        now,
                        PaymentInitiatedEvent.SOURCE,
                        correlationId,
                        paymentId,
                        orderId,
                        new PaymentInitiatedEvent.Payload(
                                customerId,
                                amount,
                                currency,
                                paymentMethod,
                                transactionReference
                        )
                );

        saveEvent(
                event.eventId(),
                event.eventType(),
                event.eventVersion(),
                paymentId,
                event,
                now
        );
    }

    @Transactional
    public void recordPaymentCompleted(
            UUID paymentId,
            UUID orderId,
            UUID customerId,
            BigDecimal amount,
            String currency,
            String paymentMethod,
            String transactionReference,
            String correlationId
    ) {

        Instant now = Instant.now();

        PaymentCompletedEvent event =
                new PaymentCompletedEvent(
                        UUID.randomUUID(),
                        PaymentCompletedEvent.EVENT_TYPE,
                        PaymentCompletedEvent.CURRENT_VERSION,
                        now,
                        PaymentCompletedEvent.SOURCE,
                        correlationId,
                        paymentId,
                        orderId,
                        new PaymentCompletedEvent.Payload(
                                customerId,
                                amount,
                                currency,
                                paymentMethod,
                                transactionReference
                        )
                );

        saveEvent(
                event.eventId(),
                event.eventType(),
                event.eventVersion(),
                paymentId,
                event,
                now
        );
    }

    @Transactional
    public void recordPaymentFailed(
            UUID paymentId,
            UUID orderId,
            UUID customerId,
            BigDecimal amount,
            String currency,
            String paymentMethod,
            String transactionReference,
            String failureCode,
            String failureReason,
            String correlationId
    ) {

        Instant now = Instant.now();

        PaymentFailedEvent event =
                new PaymentFailedEvent(
                        UUID.randomUUID(),
                        PaymentFailedEvent.EVENT_TYPE,
                        PaymentFailedEvent.CURRENT_VERSION,
                        now,
                        PaymentFailedEvent.SOURCE,
                        correlationId,
                        paymentId,
                        orderId,
                        new PaymentFailedEvent.Payload(
                                customerId,
                                amount,
                                currency,
                                paymentMethod,
                                transactionReference,
                                failureCode,
                                failureReason
                        )
                );

        saveEvent(
                event.eventId(),
                event.eventType(),
                event.eventVersion(),
                paymentId,
                event,
                now
        );
    }

    private void saveEvent(
            UUID eventId,
            String eventType,
            int eventVersion,
            UUID paymentId,
            Object event,
            Instant occurredAt
    ) {

        try {

            String payload =
                    objectMapper.writeValueAsString(event);

            PaymentOutboxEvent outboxEvent =
                    new PaymentOutboxEvent(
                            UUID.randomUUID(),
                            eventId,
                            eventType,
                            eventVersion,
                            AGGREGATE_TYPE,
                            paymentId,
                            payload,
                            occurredAt,
                            occurredAt,
                            PaymentOutboxEventStatus.PENDING,
                            0,
                            occurredAt
                    );

            outboxRepository.save(outboxEvent);

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Failed to serialize payment event: "
                            + eventType,
                    exception
            );
        }
    }
}
