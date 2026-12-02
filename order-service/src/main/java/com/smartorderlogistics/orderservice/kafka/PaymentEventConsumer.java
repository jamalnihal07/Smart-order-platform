package com.smartorderlogistics.orderservice.kafka;

import com.smartorderlogistics.orderservice.event.PaymentEvent;
import com.smartorderlogistics.orderservice.idempotency.PaymentEventProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(
                    PaymentEventConsumer.class
            );

    private static final String PAYMENT_EVENTS_TOPIC =
            "payment-events";

    private final PaymentEventProcessor
            paymentEventProcessor;

    private final KafkaConsumerMetrics
            kafkaConsumerMetrics;

    public PaymentEventConsumer(
            PaymentEventProcessor paymentEventProcessor,
            KafkaConsumerMetrics kafkaConsumerMetrics) {

        this.paymentEventProcessor =
                paymentEventProcessor;

        this.kafkaConsumerMetrics =
                kafkaConsumerMetrics;
    }

    @KafkaListener(
            topics = PAYMENT_EVENTS_TOPIC,
            groupId = "order-service-payment",
            containerFactory =
                    "orderPaymentKafkaListenerContainerFactory"
    )
    public void consume(
            PaymentEvent event,
            Acknowledgment acknowledgment) {

        try {

            log.info(
                    "Received payment event. " +
                    "eventId={}, eventType={}, orderId={}, " +
                    "paymentId={}, correlationId={}",
                    event.eventId(),
                    event.eventType(),
                    event.orderId(),
                    event.paymentId(),
                    event.correlationId()
            );

            boolean processed =
                    paymentEventProcessor.process(event);

            if (processed) {

                kafkaConsumerMetrics.recordProcessed();

                log.info(
                        "Payment event processed successfully. " +
                        "eventId={}, eventType={}, orderId={}",
                        event.eventId(),
                        event.eventType(),
                        event.orderId()
                );

            } else {

                kafkaConsumerMetrics.recordDuplicate();

                log.info(
                        "Duplicate payment event ignored. " +
                        "eventId={}, eventType={}, orderId={}",
                        event.eventId(),
                        event.eventType(),
                        event.orderId()
                );
            }

            acknowledgment.acknowledge();

        } catch (RuntimeException exception) {

            kafkaConsumerMetrics.recordFailed();

            log.error(
                    "Payment event processing failed. " +
                    "eventId={}, eventType={}, orderId={}",
                    event.eventId(),
                    event.eventType(),
                    event.orderId(),
                    exception
            );

            throw exception;
        }
    }
}