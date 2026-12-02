package com.smartorderlogistics.inventoryservice.kafka;

import com.smartorderlogistics.inventoryservice.event.OrderCreatedEvent;
import com.smartorderlogistics.inventoryservice.exception.InventoryInactiveException;
import com.smartorderlogistics.inventoryservice.exception.InventoryNotFoundException;
import com.smartorderlogistics.inventoryservice.exception.InsufficientStockException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    OrderEventConsumer.class
            );

    private static final String ORDER_EVENTS_TOPIC =
            "order-events";

    private static final String CONSUMER_GROUP =
            "inventory-service";

    private final OrderCreatedEventProcessor
            eventProcessor;

    private final InventoryReservationFailureOutboxService
            failureOutboxService;

    private final KafkaConsumerMetrics
            kafkaConsumerMetrics;

    public OrderEventConsumer(
            OrderCreatedEventProcessor eventProcessor,
            InventoryReservationFailureOutboxService
                    failureOutboxService,
            KafkaConsumerMetrics kafkaConsumerMetrics
    ) {
        this.eventProcessor = eventProcessor;
        this.failureOutboxService =
                failureOutboxService;
        this.kafkaConsumerMetrics =
                kafkaConsumerMetrics;
    }

    @KafkaListener(
            topics = ORDER_EVENTS_TOPIC,
            groupId = CONSUMER_GROUP,
            containerFactory =
                    "inventoryKafkaListenerContainerFactory"
    )
    public void consumeOrderCreated(
            ConsumerRecord<String, OrderCreatedEvent> record,
            Acknowledgment acknowledgment
    ) {

        OrderCreatedEvent event =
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

                MDC.MDCCloseable kafkaTopic =
                        MDC.putCloseable(
                                "kafkaTopic",
                                record.topic()
                        );

                MDC.MDCCloseable kafkaPartition =
                        MDC.putCloseable(
                                "kafkaPartition",
                                String.valueOf(
                                        record.partition()
                                )
                        );

                MDC.MDCCloseable kafkaOffset =
                        MDC.putCloseable(
                                "kafkaOffset",
                                String.valueOf(
                                        record.offset()
                                )
                        )
        ) {

            logger.info(
                    "Kafka OrderCreated event received"
            );

            boolean processed =
                    eventProcessor.process(event);

            if (!processed) {

                kafkaConsumerMetrics
                        .recordDuplicate();

                logger.info(
                        "Duplicate OrderCreated event ignored"
                );

            } else {

                kafkaConsumerMetrics
                        .recordProcessed();

                logger.info(
                        "OrderCreated event processed successfully"
                );
            }

            acknowledgment.acknowledge();

            logger.debug(
                    "Kafka OrderCreated event acknowledged"
            );

        } catch (
                InsufficientStockException
                        | InventoryNotFoundException
                        | InventoryInactiveException
                        exception
        ) {

            kafkaConsumerMetrics
                    .recordFailed();

            logger.warn(
                    "Inventory reservation failed " +
                    "for business reason. " +
                    "Creating InventoryReservationFailed event. " +
                    "orderId={}",
                    event.orderId(),
                    exception
            );

            failureOutboxService.recordFailure(
                    event,
                    exception
            );

            acknowledgment.acknowledge();

            logger.info(
                    "OrderCreated event acknowledged " +
                    "after durable reservation failure event"
            );

        } catch (Exception exception) {

            kafkaConsumerMetrics
                    .recordFailed();

            logger.error(
                    "Kafka OrderCreated event processing failed",
                    exception
            );

            throw exception;
        }
    }
}