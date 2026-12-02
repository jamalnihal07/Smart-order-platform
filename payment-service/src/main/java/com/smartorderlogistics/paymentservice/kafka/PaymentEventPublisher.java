package com.smartorderlogistics.paymentservice.kafka;




import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartorderlogistics.paymentservice.outbox.PaymentOutboxEvent;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventPublisher {

    private static final String PAYMENT_EVENTS_TOPIC =
            "payment-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final ObjectMapper objectMapper;

    public PaymentEventPublisher(
            KafkaTemplate<String, Object> kafkaTemplate,
            ObjectMapper objectMapper
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publish(PaymentOutboxEvent event) {

        try {

            JsonNode payload =
                    objectMapper.readTree(event.getPayload());

            kafkaTemplate.send(
                    PAYMENT_EVENTS_TOPIC,
                    event.getAggregateId().toString(),
                    payload
            );

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Failed to publish payment outbox event. "
                            + "eventId=" + event.getEventId()
                            + ", eventType=" + event.getEventType(),
                    exception
            );
        }
    }
}