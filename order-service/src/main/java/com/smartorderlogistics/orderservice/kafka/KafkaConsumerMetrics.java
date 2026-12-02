package com.smartorderlogistics.orderservice.kafka;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class KafkaConsumerMetrics {

    private static final String EVENT_TYPE_TAG =
            "payment";

    private final Counter processedEvents;

    private final Counter duplicateEvents;

    private final Counter failedEvents;

    public KafkaConsumerMetrics(
            MeterRegistry meterRegistry) {

        processedEvents =
                Counter.builder(
                        "order.kafka.payment.events.processed"
                )
                .description(
                        "Payment events successfully processed by Order Service"
                )
                .tag(
                        "event_type",
                        EVENT_TYPE_TAG
                )
                .register(meterRegistry);

        duplicateEvents =
                Counter.builder(
                        "order.kafka.payment.events.duplicates"
                )
                .description(
                        "Duplicate payment events ignored by Order Service"
                )
                .tag(
                        "event_type",
                        EVENT_TYPE_TAG
                )
                .register(meterRegistry);

        failedEvents =
                Counter.builder(
                        "order.kafka.payment.events.failed"
                )
                .description(
                        "Payment event processing failures"
                )
                .tag(
                        "event_type",
                        EVENT_TYPE_TAG
                )
                .register(meterRegistry);
    }

    public void recordProcessed() {
        processedEvents.increment();
    }

    public void recordDuplicate() {
        duplicateEvents.increment();
    }

    public void recordFailed() {
        failedEvents.increment();
    }
}