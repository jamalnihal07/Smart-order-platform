package com.smartorderlogistics.orderservice.kafka;

import com.smartorderlogistics.orderservice.event.InventoryReservationEvent;
import com.smartorderlogistics.orderservice.event.PaymentEvent;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class SagaCompensationPublisher {

    private static final String PAYMENT_EVENTS_TOPIC =
            "payment-events";

    private static final String INVENTORY_EVENTS_TOPIC =
            "inventory-events";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public SagaCompensationPublisher(
            @Qualifier("orderSagaKafkaTemplate")
            KafkaTemplate<String, Object> kafkaTemplate
    ) {

        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishPaymentRefundRequested(
            PaymentEvent event
    ) {

        kafkaTemplate.send(
                PAYMENT_EVENTS_TOPIC,
                event.orderId().toString(),
                event
        );
    }

    public void publishInventoryReleaseRequested(
            InventoryReservationEvent event
    ) {

        kafkaTemplate.send(
                INVENTORY_EVENTS_TOPIC,
                event.orderId().toString(),
                event
        );
    }
}