package com.smartorderlogistics.paymentservice.kafka;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component("paymentKafkaConsumerMetrics")
public class KafkaConsumerMetrics {

    private static final String EVENT_TYPE =
            "OrderCreated";

    private final Counter processedEvents;
    private final Counter duplicateEvents;
    private final Counter failedEvents;

    public KafkaConsumerMetrics(
            MeterRegistry meterRegistry) {

        processedEvents =
                Counter.builder(
                                "payment.kafka.events.processed")
                        .description(
                                "Number of Kafka events successfully processed")
                        .tag(
                                "event_type",
                                EVENT_TYPE)
                        .register(meterRegistry);

        duplicateEvents =
                Counter.builder(
                                "payment.kafka.events.duplicates")
                        .description(
                                "Number of duplicate Kafka events ignored")
                        .tag(
                                "event_type",
                                EVENT_TYPE)
                        .register(meterRegistry);

        failedEvents =
                Counter.builder(
                                "payment.kafka.events.failed")
                        .description(
                                "Number of Kafka event processing failures")
                        .tag(
                                "event_type",
                                EVENT_TYPE)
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