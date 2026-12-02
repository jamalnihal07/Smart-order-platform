package com.smartorderlogistics.orderservice.entity;

import com.smartorderlogistics.orderservice.exception.InvalidOrderStatusTransitionException;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderTest {

    @Test
    void transitionTo_shouldAllowPendingToConfirmed() {

        Order order = createOrder(OrderStatus.PENDING);

        order.transitionTo(OrderStatus.CONFIRMED);

        assertEquals(
                OrderStatus.CONFIRMED,
                order.getStatus()
        );
    }

    @Test
    void transitionTo_shouldAllowPendingToCancelled() {

        Order order = createOrder(OrderStatus.PENDING);

        order.transitionTo(OrderStatus.CANCELLED);

        assertEquals(
                OrderStatus.CANCELLED,
                order.getStatus()
        );
    }

    @Test
    void transitionTo_shouldAllowConfirmedToProcessing() {

        Order order = createOrder(OrderStatus.CONFIRMED);

        order.transitionTo(OrderStatus.PROCESSING);

        assertEquals(
                OrderStatus.PROCESSING,
                order.getStatus()
        );
    }

    @Test
    void transitionTo_shouldAllowConfirmedToCancelled() {

        Order order = createOrder(OrderStatus.CONFIRMED);

        order.transitionTo(OrderStatus.CANCELLED);

        assertEquals(
                OrderStatus.CANCELLED,
                order.getStatus()
        );
    }

    @Test
    void transitionTo_shouldAllowProcessingToShipped() {

        Order order = createOrder(OrderStatus.PROCESSING);

        order.transitionTo(OrderStatus.SHIPPED);

        assertEquals(
                OrderStatus.SHIPPED,
                order.getStatus()
        );
    }

    @Test
    void transitionTo_shouldAllowShippedToDelivered() {

        Order order = createOrder(OrderStatus.SHIPPED);

        order.transitionTo(OrderStatus.DELIVERED);

        assertEquals(
                OrderStatus.DELIVERED,
                order.getStatus()
        );
    }

    @Test
    void transitionTo_shouldAllowSameStatus() {

        Order order = createOrder(OrderStatus.CONFIRMED);

        order.transitionTo(OrderStatus.CONFIRMED);

        assertEquals(
                OrderStatus.CONFIRMED,
                order.getStatus()
        );
    }

    @Test
    void transitionTo_shouldRejectNullStatus() {

        Order order = createOrder(OrderStatus.PENDING);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> order.transitionTo(null)
                );

        assertEquals(
                "Order status cannot be null",
                exception.getMessage()
        );

        assertEquals(
                OrderStatus.PENDING,
                order.getStatus()
        );
    }

    @Test
    void transitionTo_shouldRejectInvalidTransitions() {

        Stream.of(
                new InvalidTransition(
                        OrderStatus.PENDING,
                        OrderStatus.PROCESSING
                ),
                new InvalidTransition(
                        OrderStatus.PENDING,
                        OrderStatus.SHIPPED
                ),
                new InvalidTransition(
                        OrderStatus.PENDING,
                        OrderStatus.DELIVERED
                ),
                new InvalidTransition(
                        OrderStatus.CONFIRMED,
                        OrderStatus.SHIPPED
                ),
                new InvalidTransition(
                        OrderStatus.CONFIRMED,
                        OrderStatus.DELIVERED
                ),
                new InvalidTransition(
                        OrderStatus.PROCESSING,
                        OrderStatus.CANCELLED
                ),
                new InvalidTransition(
                        OrderStatus.PROCESSING,
                        OrderStatus.DELIVERED
                ),
                new InvalidTransition(
                        OrderStatus.SHIPPED,
                        OrderStatus.CANCELLED
                ),
                new InvalidTransition(
                        OrderStatus.DELIVERED,
                        OrderStatus.PENDING
                ),
                new InvalidTransition(
                        OrderStatus.DELIVERED,
                        OrderStatus.CANCELLED
                ),
                new InvalidTransition(
                        OrderStatus.CANCELLED,
                        OrderStatus.PENDING
                ),
                new InvalidTransition(
                        OrderStatus.CANCELLED,
                        OrderStatus.CONFIRMED
                )
        ).forEach(
                transition -> assertInvalidTransition(
                        transition.currentStatus(),
                        transition.requestedStatus()
                )
        );
    }

    private void assertInvalidTransition(
            OrderStatus currentStatus,
            OrderStatus requestedStatus
    ) {

        Order order = createOrder(currentStatus);

        InvalidOrderStatusTransitionException exception =
                assertThrows(
                        InvalidOrderStatusTransitionException.class,
                        () -> order.transitionTo(requestedStatus)
                );

        assertEquals(
                currentStatus,
                exception.getCurrentStatus()
        );

        assertEquals(
                requestedStatus,
                exception.getRequestedStatus()
        );

        assertEquals(
                currentStatus,
                order.getStatus()
        );
    }

    private Order createOrder(OrderStatus status) {

        return Order.builder()
                .customerId(java.util.UUID.randomUUID())
                .status(status)
                .totalAmount(java.math.BigDecimal.ZERO)
                .build();
    }

    private record InvalidTransition(
            OrderStatus currentStatus,
            OrderStatus requestedStatus
    ) {
    }
}