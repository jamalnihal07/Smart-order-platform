package com.smartorderlogistics.orderservice.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartorderlogistics.orderservice.event.OrderCreatedEvent;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class OrderKafkaProducerConfiguration {

    @Value("${kafka.bootstrap-servers}")
    private String bootstrapServers;

    private Map<String, Object> baseProducerProperties() {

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
                ProducerConfig.ACKS_CONFIG,
                "all"
        );

        properties.put(
                ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,
                true
        );

        return properties;
    }

    @Bean
    public ProducerFactory<String, OrderCreatedEvent>
    orderKafkaProducerFactory() {

        Map<String, Object> properties =
                baseProducerProperties();

        properties.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                JsonSerializer.class
        );

        return new DefaultKafkaProducerFactory<>(
                properties
        );
    }

    @Bean
    public KafkaTemplate<String, OrderCreatedEvent>
    orderKafkaTemplate(
            @Qualifier("orderKafkaProducerFactory")
            ProducerFactory<String, OrderCreatedEvent>
                    producerFactory
    ) {

        return new KafkaTemplate<>(
                producerFactory
        );
    }

    @Bean
    public ProducerFactory<String, JsonNode>
    orderOutboxKafkaProducerFactory() {

        Map<String, Object> properties =
                baseProducerProperties();

        properties.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                JsonSerializer.class
        );

        return new DefaultKafkaProducerFactory<>(
                properties
        );
    }

    @Bean
    public KafkaTemplate<String, JsonNode>
    orderOutboxKafkaTemplate(
            @Qualifier("orderOutboxKafkaProducerFactory")
            ProducerFactory<String, JsonNode>
                    producerFactory
    ) {

        return new KafkaTemplate<>(
                producerFactory
        );
    }

    @Bean
    public ProducerFactory<String, Object>
    orderSagaKafkaProducerFactory() {

        Map<String, Object> properties =
                baseProducerProperties();

        properties.put(
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                JsonSerializer.class
        );

        return new DefaultKafkaProducerFactory<>(
                properties
        );
    }

    @Bean
    public KafkaTemplate<String, Object>
    orderSagaKafkaTemplate(
            @Qualifier("orderSagaKafkaProducerFactory")
            ProducerFactory<String, Object>
                    producerFactory
    ) {

        return new KafkaTemplate<>(
                producerFactory
        );
    }

    @Bean
    public ProducerFactory<String, Object>
    orderDltKafkaProducerFactory() {

        Map<Class<?>,
                org.apache.kafka.common.serialization.Serializer<?>>
                serializers =
                new LinkedHashMap<>();

        serializers.put(
                byte[].class,
                new ByteArraySerializer()
        );

        serializers.put(
                String.class,
                new StringSerializer()
        );

        serializers.put(
                Object.class,
                new JsonSerializer<>()
        );

        DelegatingByTypeSerializer
                delegatingSerializer =
                new DelegatingByTypeSerializer(
                        serializers
                );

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
                ProducerConfig.ACKS_CONFIG,
                "all"
        );

        properties.put(
                ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,
                true
        );

        DefaultKafkaProducerFactory<String, Object>
                producerFactory =
                new DefaultKafkaProducerFactory<>(
                        properties,
                        new StringSerializer(),
                        delegatingSerializer
                );

        return producerFactory;
    }

    @Bean
    public KafkaTemplate<String, Object>
    orderDltKafkaTemplate(
            @Qualifier("orderDltKafkaProducerFactory")
            ProducerFactory<String, Object>
                    producerFactory
    ) {

        return new KafkaTemplate<>(
                producerFactory
        );
    }
}