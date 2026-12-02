package com.smartorderlogistics.orderservice.outbox;

public enum OutboxEventStatus {

    PENDING,

    PROCESSING,

    PUBLISHED,

    FAILED
}