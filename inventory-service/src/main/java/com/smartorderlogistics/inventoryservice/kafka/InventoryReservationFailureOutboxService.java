package com.smartorderlogistics.inventoryservice.kafka;

import com.smartorderlogistics.inventoryservice.event.InventoryReservationEvent;
import com.smartorderlogistics.inventoryservice.event.OrderCreatedEvent;
import com.smartorderlogistics.inventoryservice.outbox.InventoryOutboxEvent;
import com.smartorderlogistics.inventoryservice.outbox.InventoryOutboxEventRepository;
import com.smartorderlogistics.inventoryservice.outbox.InventoryOutboxEventStatus;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

@Service
public class InventoryReservationFailureOutboxService {

    private final InventoryOutboxEventRepository
            outboxEventRepository;

    private final ObjectMapper objectMapper;

    public InventoryReservationFailureOutboxService(
            InventoryOutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper
    ) {
        this.outboxEventRepository =
                outboxEventRepository;

        this.objectMapper =
                objectMapper;
    }

    @Transactional(
            propagation = Propagation.REQUIRES_NEW
    )
    public void recordFailure(
            OrderCreatedEvent event,
            Throwable exception
    ) {

        UUID failureEventId =
                UUID.nameUUIDFromBytes(
                        (
                                "inventory-reservation-failed:"
                                        + event.eventId()
                        ).getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        InventoryReservationEvent failureEvent =
                new InventoryReservationEvent(
                        failureEventId,
                        InventoryReservationEvent
                                .INVENTORY_RESERVATION_FAILED,
                        InventoryReservationEvent
                                .CURRENT_VERSION,
                        Instant.now(),
                        InventoryReservationEvent
                                .SOURCE,
                        event.correlationId(),
                        event.orderId(),
                        new InventoryReservationEvent.Payload(
                                event.payload()
                                        .items()
                                        .stream()
                                        .map(item ->
                                                new InventoryReservationEvent.Item(
                                                        item.productId(),
                                                        item.quantity()
                                                )
                                        )
                                        .toList(),
                                exception
                                        .getClass()
                                        .getSimpleName(),
                                exception.getMessage()
                        )
                );

        try {

            String payload =
                    objectMapper.writeValueAsString(
                            failureEvent
                    );

            InventoryOutboxEvent outboxEvent =
                    new InventoryOutboxEvent(
                            UUID.randomUUID(),
                            failureEvent.eventId(),
                            failureEvent.eventType(),
                            failureEvent.eventVersion(),
                            "ORDER",
                            event.orderId(),
                            payload,
                            failureEvent.occurredAt(),
                            Instant.now(),
                            InventoryOutboxEventStatus.PENDING,
                            0,
                            Instant.now()
                    );

            outboxEventRepository.save(
                    outboxEvent
            );

        } catch (
                JacksonException serializationException
        ) {

            throw new IllegalStateException(
                    "Unable to serialize inventory "
                            + "reservation failure event",
                    serializationException
            );
        }
    }
}