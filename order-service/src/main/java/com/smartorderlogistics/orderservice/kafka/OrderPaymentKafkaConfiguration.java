package com.smartorderlogistics.orderservice.kafka;

import com.smartorderlogistics.orderservice.event.PaymentEvent;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;

@Configuration
public class OrderPaymentKafkaConfiguration {

    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String,
            PaymentEvent>
    orderPaymentKafkaListenerContainerFactory(
            ConsumerFactory<String, PaymentEvent>
                    consumerFactory
    ) {

        ConcurrentKafkaListenerContainerFactory<
                String,
                PaymentEvent>
                factory =
                new ConcurrentKafkaListenerContainerFactory<>();

        factory.setConsumerFactory(
                consumerFactory
        );

        factory.getContainerProperties()
                .setAckMode(
                        ContainerProperties.AckMode.MANUAL
                );

        return factory;
    }
}