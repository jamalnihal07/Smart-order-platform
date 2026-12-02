package com.smartorderlogistics.inventoryservice.kafka;

import com.smartorderlogistics.inventoryservice.event.OrderCreatedEvent;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;

import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;

import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;

import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

import org.springframework.kafka.listener.ContainerProperties;

import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import tools.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class InventoryKafkaConfiguration {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;


    // ============================================================
    // PRODUCER CONFIGURATION
    // ============================================================

    @Bean
    public ProducerFactory<String, JsonNode>
    inventoryKafkaProducerFactory() {

        Map<String, Object> properties =
                new HashMap<>();

        properties.put(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        properties.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class
        );

        properties.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                JsonSerializer.class
        );

        /*
         * Wait for all in-sync replicas.
         */
        properties.put(
                ProducerConfig.ACKS_CONFIG,
                "all"
        );

        /*
         * Prevent duplicate records caused by producer retries.
         */
        properties.put(
                ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,
                true
        );

        return new DefaultKafkaProducerFactory<>(
                properties
        );
    }


    @Bean
    public KafkaTemplate<String, JsonNode>
    inventoryKafkaTemplate(
            ProducerFactory<String, JsonNode>
                    producerFactory
    ) {

        return new KafkaTemplate<>(
                producerFactory
        );
    }


    // ============================================================
    // CONSUMER CONFIGURATION
    // ============================================================

    @Bean
    public ConsumerFactory<String, OrderCreatedEvent>
    inventoryKafkaConsumerFactory() {

        Map<String, Object> properties =
                new HashMap<>();

        properties.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        properties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                "inventory-service"
        );

        properties.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class
        );

        /*
         * ErrorHandlingDeserializer allows deserialization
         * failures to be handled by Spring Kafka's error
         * handling infrastructure instead of killing the
         * consumer immediately.
         */
        properties.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                ErrorHandlingDeserializer.class
        );

        properties.put(
                ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS,
                JsonDeserializer.class
        );

        /*
         * Tell JsonDeserializer exactly which event class
         * this consumer expects.
         */
        properties.put(
                JsonDeserializer.VALUE_DEFAULT_TYPE,
                OrderCreatedEvent.class.getName()
        );

        /*
         * Do not require trusted package headers for this
         * application-owned event.
         */
        properties.put(
                JsonDeserializer.TRUSTED_PACKAGES,
                "com.smartorderlogistics.inventoryservice.event"
        );

        /*
         * Start from the earliest available record when
         * this consumer group has no committed offset.
         */
        properties.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest"
        );

        /*
         * We explicitly acknowledge messages in
         * OrderEventConsumer, so automatic commits
         * should not control acknowledgement semantics.
         */
        properties.put(
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
                false
        );

        return new DefaultKafkaConsumerFactory<>(
                properties
        );
    }


    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String,
            OrderCreatedEvent>
    inventoryKafkaListenerContainerFactory(
            ConsumerFactory<String, OrderCreatedEvent>
                    consumerFactory
    ) {

        ConcurrentKafkaListenerContainerFactory<
                String,
                OrderCreatedEvent
                > factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(
                consumerFactory
        );

        /*
         * OrderEventConsumer explicitly calls:
         *
         * acknowledgment.acknowledge()
         *
         * Therefore manual acknowledgement is required.
         */
        factory.getContainerProperties()
                .setAckMode(
                        ContainerProperties.AckMode.MANUAL
                );

        return factory;
    }
}