package com.smartorderlogistics.orderservice;

import com.smartorderlogistics.orderservice.outbox.OutboxPublisherProperties;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(
        OutboxPublisherProperties.class
)
public class OrderServiceApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                OrderServiceApplication.class,
                args
        );
    }
}