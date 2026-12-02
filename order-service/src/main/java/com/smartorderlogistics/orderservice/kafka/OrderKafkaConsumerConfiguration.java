package com.smartorderlogistics.orderservice.kafka;

import com.smartorderlogistics.orderservice.event.InventoryReservationEvent;
import com.smartorderlogistics.orderservice.event.PaymentEvent;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;

import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class OrderKafkaConsumerConfiguration {

    @Value("${kafka.bootstrap-servers}")
    private String bootstrapServers;

    private Map<String, Object> baseConsumerProperties(
            Class<?> eventType,
            String groupId
    ) {

        Map<String, Object> properties =
                new HashMap<>();

        properties.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        properties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                groupId
        );

        properties.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class
        );

        properties.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ErrorHandlingDeserializer.class
        );

        properties.put(
                ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS,
                JsonDeserializer.class
        );

        properties.put(
                JsonDeserializer.VALUE_DEFAULT_TYPE,
                eventType.getName()
        );

        properties.put(
                JsonDeserializer.TRUSTED_PACKAGES,
                "com.smartorderlogistics.orderservice.event"
        );

        properties.put(
                "spring.json.use.type.headers",
                false
        );

        properties.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest"
        );

        properties.put(
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
                false
        );

        return properties;
    }

    @Bean
    public ConsumerFactory<String, InventoryReservationEvent>
    orderInventoryKafkaConsumerFactory() {

        return new DefaultKafkaConsumerFactory<>(
                baseConsumerProperties(
                        InventoryReservationEvent.class,
                        "order-service-inventory"
                )
        );
    }

    @Bean
    public ConsumerFactory<String, PaymentEvent>
    orderPaymentKafkaConsumerFactory() {

        return new DefaultKafkaConsumerFactory<>(
                baseConsumerProperties(
                        PaymentEvent.class,
                        "order-service-payment"
                )
        );
    }
}