package com.smartorderlogistics.orderservice.exception;

import com.smartorderlogistics.orderservice.entity.OrderStatus;

public class InvalidOrderStatusTransitionException
        extends RuntimeException {

    private final OrderStatus currentStatus;
    private final OrderStatus requestedStatus;

    public InvalidOrderStatusTransitionException(
            OrderStatus currentStatus,
            OrderStatus requestedStatus
    ) {
        super(
                "Invalid order status transition from "
                        + currentStatus
                        + " to "
                        + requestedStatus
        );

        this.currentStatus = currentStatus;
        this.requestedStatus = requestedStatus;
    }

    public OrderStatus getCurrentStatus() {
        return currentStatus;
    }

    public OrderStatus getRequestedStatus() {
        return requestedStatus;
    }
}