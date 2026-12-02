package com.smartorderlogistics.orderservice.kafka;

import com.smartorderlogistics.orderservice.event.InventoryReservationEvent;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;

@Configuration
public class OrderInventoryKafkaConfiguration {

    @Bean
    public ConcurrentKafkaListenerContainerFactory<
            String,
            InventoryReservationEvent>
    orderInventoryKafkaListenerContainerFactory(
            ConsumerFactory<String, InventoryReservationEvent>
                    consumerFactory
    ) {

        ConcurrentKafkaListenerContainerFactory<
                String,
                InventoryReservationEvent>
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