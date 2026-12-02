package com.smartorderlogistics.inventoryservice.kafka;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class KafkaConsumerMetrics {

    private static final String EVENT_TYPE = "OrderCreated";

    private final Counter processedEvents;

    private final Counter duplicateEvents;

    private final Counter failedEvents;

    public KafkaConsumerMetrics(MeterRegistry meterRegistry) {

        this.processedEvents =
                Counter.builder("inventory.kafka.events.processed")
                        .description("Number of Kafka events successfully processed")
                        .tag("event_type", EVENT_TYPE)
                        .register(meterRegistry);

        this.duplicateEvents =
                Counter.builder("inventory.kafka.events.duplicates")
                        .description("Number of duplicate Kafka events ignored")
                        .tag("event_type", EVENT_TYPE)
                        .register(meterRegistry);

        this.failedEvents =
                Counter.builder("inventory.kafka.events.failed")
                        .description("Number of Kafka event processing failures")
                        .tag("event_type", EVENT_TYPE)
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