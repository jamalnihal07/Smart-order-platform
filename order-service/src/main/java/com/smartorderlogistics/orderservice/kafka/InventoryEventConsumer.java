package com.smartorderlogistics.orderservice.kafka;

import com.smartorderlogistics.orderservice.event.InventoryReservationEvent;
import com.smartorderlogistics.orderservice.idempotency.InventoryEventProcessor;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class InventoryEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(
                    InventoryEventConsumer.class
            );

    private static final String INVENTORY_EVENTS_TOPIC =
            "inventory-events";

    private static final String CONSUMER_GROUP =
            "order-service-inventory";

    private final InventoryEventProcessor
            inventoryEventProcessor;

    private final KafkaConsumerMetrics
            kafkaConsumerMetrics;

    public InventoryEventConsumer(
            InventoryEventProcessor inventoryEventProcessor,
            KafkaConsumerMetrics kafkaConsumerMetrics
    ) {
        this.inventoryEventProcessor =
                inventoryEventProcessor;

        this.kafkaConsumerMetrics =
                kafkaConsumerMetrics;
    }

    @KafkaListener(
            topics = INVENTORY_EVENTS_TOPIC,
            groupId = CONSUMER_GROUP,
            containerFactory =
                    "orderInventoryKafkaListenerContainerFactory"
    )
    public void consume(
            ConsumerRecord<
                    String,
                    InventoryReservationEvent> record,
            Acknowledgment acknowledgment
    ) {

        InventoryReservationEvent event =
                record.value();

        try (
                MDC.MDCCloseable eventId =
                        MDC.putCloseable(
                                "eventId",
                                event.eventId().toString()
                        );

                MDC.MDCCloseable eventType =
                        MDC.putCloseable(
                                "eventType",
                                event.eventType()
                        );

                MDC.MDCCloseable orderId =
                        MDC.putCloseable(
                                "orderId",
                                event.orderId().toString()
                        );

                MDC.MDCCloseable correlationId =
                        MDC.putCloseable(
                                "correlationId",
                                event.correlationId()
                        );

                MDC.MDCCloseable topic =
                        MDC.putCloseable(
                                "kafkaTopic",
                                record.topic()
                        );

                MDC.MDCCloseable partition =
                        MDC.putCloseable(
                                "kafkaPartition",
                                String.valueOf(
                                        record.partition()
                                )
                        );

                MDC.MDCCloseable offset =
                        MDC.putCloseable(
                                "kafkaOffset",
                                String.valueOf(
                                        record.offset()
                                )
                        )
        ) {

            log.info(
                    "Inventory event received"
            );

            boolean processed =
                    inventoryEventProcessor.process(
                            event
                    );

            if (processed) {

                kafkaConsumerMetrics
                        .recordProcessed();

                log.info(
                        "Inventory event processed successfully"
                );

            } else {

                kafkaConsumerMetrics
                        .recordDuplicate();

                log.info(
                        "Duplicate inventory event ignored"
                );
            }

            acknowledgment.acknowledge();

            log.debug(
                    "Inventory Kafka event acknowledged"
            );
        }
        catch (Exception exception) {

            kafkaConsumerMetrics
                    .recordFailed();

            log.error(
                    "Inventory Kafka event processing failed",
                    exception
            );

            throw exception;
        }
    }
}