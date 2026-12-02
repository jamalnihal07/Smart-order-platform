package com.smartorderlogistics.paymentservice.kafka;

import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConsumerErrorHandlerConfiguration {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    KafkaConsumerErrorHandlerConfiguration.class
            );

    @Bean
    public DeadLetterPublishingRecoverer
    paymentDeadLetterPublishingRecoverer(
            KafkaTemplate<String, Object> kafkaTemplate) {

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
    public ConsumerRecordRecoverer
    paymentLoggingConsumerRecordRecoverer(
            DeadLetterPublishingRecoverer
                    paymentDeadLetterPublishingRecoverer) {

        return (consumerRecord, exception) -> {

            logger.error(
                    "Kafka record moved to DLT. " +
                    "topic={}, partition={}, offset={}, key={}, " +
                    "exceptionType={}, message={}",
                    consumerRecord.topic(),
                    consumerRecord.partition(),
                    consumerRecord.offset(),
                    consumerRecord.key(),
                    exception.getClass().getSimpleName(),
                    exception.getMessage(),
                    exception
            );

            paymentDeadLetterPublishingRecoverer.accept(
                    consumerRecord,
                    exception
            );
        };
    }

    @Bean
    public DefaultErrorHandler paymentKafkaErrorHandler(
            ConsumerRecordRecoverer
                    paymentLoggingConsumerRecordRecoverer) {

        FixedBackOff backOff =
                new FixedBackOff(
                        2_000L,
                        3L
                );

        return new DefaultErrorHandler(
                paymentLoggingConsumerRecordRecoverer,
                backOff
        );
    }
}