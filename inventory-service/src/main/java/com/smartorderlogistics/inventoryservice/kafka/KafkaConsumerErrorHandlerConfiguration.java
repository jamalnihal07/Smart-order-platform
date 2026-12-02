package com.smartorderlogistics.inventoryservice.kafka;

import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringSerializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;

import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;

import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class KafkaConsumerErrorHandlerConfiguration {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    KafkaConsumerErrorHandlerConfiguration.class
            );

    private static final String DEAD_LETTER_TOPIC_SUFFIX =
            ".DLT";

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    /**
     * KafkaTemplate used to publish failed Kafka records
     * to Dead Letter Topics.
     */
    @Bean
    public KafkaTemplate<String, Object>
    kafkaDeadLetterTemplate() {

        Map<Class<?>, Serializer<?>>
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

        Map<String, Object> producerProperties =
                new HashMap<>();

        /*
         * IMPORTANT:
         *
         * Local:
         * localhost:9092
         *
         * Docker:
         * smart-order-kafka:9092
         *
         * The actual value comes from:
         *
         * spring.kafka.bootstrap-servers
         */
        producerProperties.put(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                bootstrapServers
        );

        producerProperties.put(
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class
        );

        producerProperties.put(
                ProducerConfig.ACKS_CONFIG,
                "all"
        );

        producerProperties.put(
                ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG,
                true
        );

        DefaultKafkaProducerFactory<String, Object>
                producerFactory =
                new DefaultKafkaProducerFactory<>(
                        producerProperties,
                        new StringSerializer(),
                        delegatingSerializer
                );

        return new KafkaTemplate<>(
                producerFactory
        );
    }

    /**
     * Publishes failed Kafka records to:
     *
     *     <original-topic>.DLT
     *
     * Example:
     *
     *     order-events
     *          ↓
     *     order-events.DLT
     *
     * The original partition is preserved.
     */
    @Bean
    public DeadLetterPublishingRecoverer
    deadLetterPublishingRecoverer(
            KafkaTemplate<String, Object>
                    kafkaDeadLetterTemplate
    ) {

        return new DeadLetterPublishingRecoverer(
                kafkaDeadLetterTemplate,
                (consumerRecord, exception) ->
                        new TopicPartition(
                                consumerRecord.topic()
                                        + DEAD_LETTER_TOPIC_SUFFIX,
                                consumerRecord.partition()
                        )
        );
    }

    /**
     * Logs the failed Kafka record and then sends
     * it to the Dead Letter Topic.
     */
    @Bean
    public ConsumerRecordRecoverer
    loggingConsumerRecordRecoverer(
            DeadLetterPublishingRecoverer
                    deadLetterPublishingRecoverer
    ) {

        return (consumerRecord, exception) -> {

            logger.error(
                    "Kafka event moved to DLT. " +
                    "topic={}, partition={}, offset={}, " +
                    "key={}, exceptionType={}, message={}",
                    consumerRecord.topic(),
                    consumerRecord.partition(),
                    consumerRecord.offset(),
                    consumerRecord.key(),
                    exception.getClass().getSimpleName(),
                    exception.getMessage(),
                    exception
            );

            deadLetterPublishingRecoverer.accept(
                    consumerRecord,
                    exception
            );
        };
    }

    /**
     * Kafka retry policy:
     *
     * Initial attempt
     *       ↓
     * Retry 1 after 2 seconds
     *       ↓
     * Retry 2 after 2 seconds
     *       ↓
     * Retry 3 after 2 seconds
     *       ↓
     * DLT
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            ConsumerRecordRecoverer
                    loggingConsumerRecordRecoverer
    ) {

        FixedBackOff backOff =
                new FixedBackOff(
                        2_000L,
                        3L
                );

        return new DefaultErrorHandler(
                loggingConsumerRecordRecoverer,
                backOff
        );
    }
}