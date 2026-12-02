package com.smartorderlogistics.orderservice.kafka;

import org.apache.kafka.common.TopicPartition;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;

import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerErrorHandlerConfiguration {

    @Bean
    public DeadLetterPublishingRecoverer
    orderKafkaDeadLetterPublishingRecoverer(
            @Qualifier("orderDltKafkaTemplate")
            KafkaTemplate<String, Object> kafkaTemplate
    ) {

        return new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (consumerRecord, exception) ->
                        new TopicPartition(
                                consumerRecord.topic() + ".DLT",
                                consumerRecord.partition()
                        )
        );
    }

    @Bean
    public DefaultErrorHandler
    orderKafkaErrorHandler(
            DeadLetterPublishingRecoverer recoverer
    ) {

        FixedBackOff backOff =
                new FixedBackOff(
                        2_000L,
                        3L
                );

        return new DefaultErrorHandler(
                recoverer,
                backOff
        );
    }
}