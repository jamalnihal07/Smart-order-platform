
package com.smartorderlogistics.inventoryservice.outbox;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.apache.kafka.common.KafkaException;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class InventoryOutboxPublisher {

    private static final String INVENTORY_EVENTS_TOPIC =
            "inventory-events";

    private final InventoryOutboxEventRepository repository;

    private final KafkaTemplate<String, JsonNode>
            kafkaTemplate;

    private final ObjectMapper objectMapper;

    private final InventoryOutboxPublisherProperties properties;

    private final InventoryOutboxTransactionService
            transactionService;

    public InventoryOutboxPublisher(
            InventoryOutboxEventRepository repository,
            KafkaTemplate<String, JsonNode> kafkaTemplate,
            ObjectMapper objectMapper,
            InventoryOutboxPublisherProperties properties,
            InventoryOutboxTransactionService transactionService
    ) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.transactionService = transactionService;
    }

    @Scheduled(fixedDelay = 1000)
    public void publishPendingEvents() {

        transactionService.recoverStaleEvents();

        Instant now = Instant.now();

        List<InventoryOutboxEvent> events =
                repository.findRetryableEvents(
                        InventoryOutboxEventStatus.PENDING,
                        now,
                        PageRequest.of(
                                0,
                                properties.getBatchSize()
                        )
                );

        for (InventoryOutboxEvent event : events) {

            publishIfClaimed(event);
        }
    }

    private void publishIfClaimed(
            InventoryOutboxEvent event
    ) {

        Instant processingStartedAt =
                Instant.now();

        int claimed =
                transactionService.claimEvent(
                        event,
                        processingStartedAt
                );

        if (claimed == 0) {
            return;
        }

        try {

            JsonNode payload =
                    objectMapper.readTree(
                            event.getPayload()
                    );

            kafkaTemplate.send(
                    INVENTORY_EVENTS_TOPIC,
                    event.getAggregateId().toString(),
                    payload
            ).whenComplete(
                    (result, exception) -> {

                        if (exception == null) {

                            transactionService.markPublished(
                                    event
                            );

                        } else {

                            transactionService.handleFailure(
                                    event,
                                    exception
                            );
                        }
                    }
            );

        } catch (JacksonException exception) {

            transactionService.handleFailure(
                    event,
                    exception
            );

        } catch (KafkaException exception) {

            transactionService.handleFailure(
                    event,
                    exception
            );
        }
    }
}
