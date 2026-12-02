package com.smartorderlogistics.inventoryservice.kafka;

import com.smartorderlogistics.inventoryservice.dto.request.ReserveStockRequest;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;
import com.smartorderlogistics.inventoryservice.event.InventoryReservationEvent;
import com.smartorderlogistics.inventoryservice.event.OrderCreatedEvent;
import com.smartorderlogistics.inventoryservice.exception.InventoryInactiveException;
import com.smartorderlogistics.inventoryservice.exception.InventoryNotFoundException;
import com.smartorderlogistics.inventoryservice.exception.InsufficientStockException;
import com.smartorderlogistics.inventoryservice.idempotency.ProcessedEventRepository;
import com.smartorderlogistics.inventoryservice.outbox.InventoryOutboxEvent;
import com.smartorderlogistics.inventoryservice.outbox.InventoryOutboxEventRepository;
import com.smartorderlogistics.inventoryservice.outbox.InventoryOutboxEventStatus;
import com.smartorderlogistics.inventoryservice.service.InventoryService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OrderCreatedEventProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(
                    OrderCreatedEventProcessor.class
            );

    private final ProcessedEventRepository
            processedEventRepository;

    private final InventoryService inventoryService;

    private final InventoryOutboxEventRepository
            outboxEventRepository;

    private final ObjectMapper objectMapper;

    public OrderCreatedEventProcessor(
            ProcessedEventRepository processedEventRepository,
            InventoryService inventoryService,
            InventoryOutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper
    ) {
        this.processedEventRepository =
                processedEventRepository;

        this.inventoryService =
                inventoryService;

        this.outboxEventRepository =
                outboxEventRepository;

        this.objectMapper =
                objectMapper;
    }

    @Transactional
    public boolean process(
            OrderCreatedEvent event
    ) {

        validateEvent(event);

        Instant now = Instant.now();

        int insertedRows =
                processedEventRepository.tryMarkProcessed(
                        UUID.randomUUID(),
                        event.eventId(),
                        event.eventType(),
                        event.orderId(),
                        now,
                        now
                );

        if (insertedRows == 0) {

            log.info(
                    "OrderCreated event already processed. " +
                    "eventId={}, orderId={}",
                    event.eventId(),
                    event.orderId()
            );

            return false;
        }

        for (OrderCreatedEvent.Item item :
                event.payload().items()) {

        	ReserveStockRequest request =
        	        new ReserveStockRequest(
        	                item.quantity().longValue()
        	        );

            String idempotencyKey =
                    buildReservationIdempotencyKey(
                            event.eventId(),
                            item.productId()
                    );

            InventoryResponse response =
                    inventoryService.reserveStock(
                            item.productId(),
                            request,
                            idempotencyKey
                    );

            log.info(
                    "Inventory reserved. " +
                    "eventId={}, orderId={}, productId={}, " +
                    "quantity={}, availableQuantity={}",
                    event.eventId(),
                    event.orderId(),
                    response.productId(),
                    item.quantity(),
                    response.availableQuantity()
            );
        }

        InventoryReservationEvent reservationEvent =
                new InventoryReservationEvent(
                        UUID.randomUUID(),
                        InventoryReservationEvent
                                .INVENTORY_RESERVED,
                        InventoryReservationEvent
                                .CURRENT_VERSION,
                        now,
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
                                null,
                                null
                        )
                );

        saveOutboxEvent(
                reservationEvent,
                event.orderId(),
                now
        );

        return true;
    }

    private void validateEvent(
            OrderCreatedEvent event
    ) {

        if (event == null) {
            throw new IllegalArgumentException(
                    "OrderCreated event cannot be null"
            );
        }

        if (!OrderCreatedEvent.EVENT_TYPE.equals(
                event.eventType()
        )) {
            throw new IllegalArgumentException(
                    "Unsupported event type: "
                            + event.eventType()
            );
        }

        if (event.orderId() == null) {
            throw new IllegalArgumentException(
                    "OrderCreated event orderId is required"
            );
        }

        if (event.payload() == null) {
            throw new IllegalArgumentException(
                    "OrderCreated event payload is required"
            );
        }

        if (event.payload().items() == null
                || event.payload().items().isEmpty()) {

            throw new IllegalArgumentException(
                    "OrderCreated event must contain " +
                    "at least one order item"
            );
        }

        for (OrderCreatedEvent.Item item :
                event.payload().items()) {

            if (item == null
                    || item.productId() == null) {

                throw new IllegalArgumentException(
                        "OrderCreated event contains " +
                        "an item without productId"
                );
            }

            if (item.quantity() == null
                    || item.quantity() <= 0) {

                throw new IllegalArgumentException(
                        "OrderCreated event contains " +
                        "an invalid item quantity"
                );
            }
        }
    }

    private String buildReservationIdempotencyKey(
            UUID eventId,
            UUID productId
    ) {

        return "order-created:"
                + eventId
                + ":product:"
                + productId;
    }

    private void saveOutboxEvent(
            InventoryReservationEvent event,
            UUID orderId,
            Instant now
    ) {

        try {

            String payload =
                    objectMapper.writeValueAsString(
                            event
                    );

            InventoryOutboxEvent outboxEvent =
                    new InventoryOutboxEvent(
                            UUID.randomUUID(),
                            event.eventId(),
                            event.eventType(),
                            event.eventVersion(),
                            "ORDER",
                            orderId,
                            payload,
                            event.occurredAt(),
                            now,
                            InventoryOutboxEventStatus.PENDING,
                            0,
                            now
                    );

            outboxEventRepository.save(
                    outboxEvent
            );

        } catch (JacksonException exception) {

            throw new IllegalStateException(
                    "Unable to serialize inventory reservation event",
                    exception
            );
        }
    }
}