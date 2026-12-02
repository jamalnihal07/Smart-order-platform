package com.smartorderlogistics.orderservice.idempotency;

import com.smartorderlogistics.orderservice.entity.InventoryReservationStatus;
import com.smartorderlogistics.orderservice.entity.Order;
import com.smartorderlogistics.orderservice.entity.OrderStatus;
import com.smartorderlogistics.orderservice.event.InventoryReservationEvent;
import com.smartorderlogistics.orderservice.exception.OrderNotFoundException;
import com.smartorderlogistics.orderservice.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class InventoryEventProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(
                    InventoryEventProcessor.class
            );

    private final ProcessedEventRepository
            processedEventRepository;

    private final OrderRepository orderRepository;

    public InventoryEventProcessor(
            ProcessedEventRepository processedEventRepository,
            OrderRepository orderRepository
    ) {
        this.processedEventRepository =
                processedEventRepository;

        this.orderRepository =
                orderRepository;
    }

    @Transactional
    public boolean process(
            InventoryReservationEvent event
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
                    "Inventory event already processed. " +
                    "eventId={}, eventType={}, orderId={}",
                    event.eventId(),
                    event.eventType(),
                    event.orderId()
            );

            return false;
        }

        Order order =
                orderRepository.findById(event.orderId())
                        .orElseThrow(
                                () -> new OrderNotFoundException(
                                        event.orderId()
                                )
                        );

        switch (event.eventType()) {

            case InventoryReservationEvent.INVENTORY_RESERVED ->
                    handleInventoryReserved(
                            order,
                            event
                    );

            case InventoryReservationEvent
                    .INVENTORY_RESERVATION_FAILED ->
                    handleInventoryReservationFailed(
                            order,
                            event
                    );

            default ->
                    throw new IllegalArgumentException(
                            "Unsupported inventory event type: "
                                    + event.eventType()
                    );
        }

        return true;
    }

    private void handleInventoryReserved(
            Order order,
            InventoryReservationEvent event
    ) {

        if (order.getStatus() == OrderStatus.CANCELLED) {

            log.warn(
                    "Ignoring InventoryReserved for cancelled order. " +
                    "orderId={}, eventId={}",
                    order.getId(),
                    event.eventId()
            );

            return;
        }

        if (order.getInventoryReservationStatus()
                == InventoryReservationStatus.RESERVED) {

            log.info(
                    "Inventory is already reserved for order. " +
                    "orderId={}, eventId={}",
                    order.getId(),
                    event.eventId()
            );

            return;
        }

        order.setInventoryReservationStatus(
                InventoryReservationStatus.RESERVED
        );

        boolean confirmed =
                order.tryConfirmAfterDependencies();

        log.info(
                "Inventory reservation recorded. " +
                "orderId={}, eventId={}, " +
                "paymentStatus={}, orderStatus={}, confirmed={}",
                order.getId(),
                event.eventId(),
                order.getPaymentWorkflowStatus(),
                order.getStatus(),
                confirmed
        );
    }

    private void handleInventoryReservationFailed(
            Order order,
            InventoryReservationEvent event
    ) {

        if (order.getStatus() == OrderStatus.CANCELLED) {

            log.info(
                    "Order already cancelled after inventory failure. " +
                    "orderId={}, eventId={}",
                    order.getId(),
                    event.eventId()
            );

            return;
        }

        order.setInventoryReservationStatus(
                InventoryReservationStatus.FAILED
        );

        order.transitionTo(
                OrderStatus.CANCELLED
        );

        log.warn(
                "Inventory reservation failed. " +
                "Order cancelled. " +
                "orderId={}, eventId={}, " +
                "failureCode={}, failureReason={}",
                order.getId(),
                event.eventId(),
                event.payload().failureCode(),
                event.payload().failureReason()
        );
    }

    private void validateEvent(
            InventoryReservationEvent event
    ) {

        if (event == null) {
            throw new IllegalArgumentException(
                    "Inventory event cannot be null"
            );
        }

        if (event.eventId() == null) {
            throw new IllegalArgumentException(
                    "Inventory event eventId is required"
            );
        }

        if (event.eventType() == null
                || event.eventType().isBlank()) {
            throw new IllegalArgumentException(
                    "Inventory event eventType is required"
            );
        }

        if (event.orderId() == null) {
            throw new IllegalArgumentException(
                    "Inventory event orderId is required"
            );
        }

        if (event.payload() == null) {
            throw new IllegalArgumentException(
                    "Inventory event payload is required"
            );
        }
    }
}