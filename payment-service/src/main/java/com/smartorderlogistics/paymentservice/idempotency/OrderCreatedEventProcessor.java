package com.smartorderlogistics.paymentservice.idempotency;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartorderlogistics.paymentservice.event.OrderCreatedEvent;



@Service
public class OrderCreatedEventProcessor {

    private final ProcessedEventRepository processedEventRepository;

    public OrderCreatedEventProcessor(
            ProcessedEventRepository processedEventRepository) {

        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public boolean process(OrderCreatedEvent event) {

        Instant now = Instant.now();

        int insertedRows =
                processedEventRepository.tryMarkProcessed(
                        UUID.randomUUID(),
                        event.eventId(),
                        event.eventType(),
                        event.orderId(),
                        now,
                        now
                );

        if (insertedRows == 0) {
            return false;
        }

        

        return true;
    }
}
