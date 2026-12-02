package com.smartorderlogistics.paymentservice.outbox;

public enum PaymentOutboxEventStatus {

    PENDING,

    PROCESSING,

    PUBLISHED,

    FAILED
}
