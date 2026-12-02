package com.smartorderlogistics.orderservice.outbox;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class OutboxPublisher {

    private static final String ORDER_EVENTS_TOPIC = "order-events";

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, JsonNode> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final OutboxPublisherProperties properties;

    public OutboxPublisher(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, JsonNode> kafkaTemplate,
            ObjectMapper objectMapper,
            OutboxPublisherProperties properties
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Scheduled(fixedDelay = 1000)
    public void publishPendingEvents() {

        Instant now = Instant.now();

        List<OutboxEvent> events =
                outboxEventRepository.findRetryableEvents(
                        OutboxEventStatus.PENDING,
                        now,
                        PageRequest.of(
                                0,
                                properties.getBatchSize()
                        )
                );

        for (OutboxEvent event : events) {
            publish(event);
        }
    }

    private void publish(OutboxEvent event) {

        try {

            JsonNode payload =
                    objectMapper.readTree(event.getPayload());

            kafkaTemplate.send(
                    ORDER_EVENTS_TOPIC,
                    event.getAggregateId().toString(),
                    payload
            ).whenComplete((result, exception) -> {

                if (exception == null) {
                    handleSuccess(event);
                } else {
                    handleFailure(event, exception);
                }
            });

        } catch (Exception exception) {
            handleFailure(event, exception);
        }
    }

    private void handleSuccess(OutboxEvent event) {

        event.markPublished(Instant.now());

        outboxEventRepository.save(event);
    }

    private void handleFailure(
            OutboxEvent event,
            Throwable exception
    ) {

        String errorMessage = extractErrorMessage(exception);

        int nextRetryCount = event.getRetryCount() + 1;

        if (nextRetryCount >= properties.getMaxRetries()) {

            event.markFailed(errorMessage);

            outboxEventRepository.save(event);

            return;
        }

        Duration retryDelay =
                calculateBackoff(nextRetryCount);

        Instant nextAttemptAt =
                Instant.now().plus(retryDelay);

        event.scheduleRetry(
                nextAttemptAt,
                errorMessage
        );

        outboxEventRepository.save(event);
    }

    private Duration calculateBackoff(int retryCount) {

        long initialSeconds =
                properties
                        .getInitialBackoff()
                        .toSeconds();

        long maxSeconds =
                properties
                        .getMaxBackoff()
                        .toSeconds();

        long multiplier =
                1L << Math.min(retryCount - 1, 30);

        long calculatedSeconds;

        try {
            calculatedSeconds =
                    Math.multiplyExact(
                            initialSeconds,
                            multiplier
                    );
        } catch (ArithmeticException exception) {
            calculatedSeconds = maxSeconds;
        }

        return Duration.ofSeconds(
                Math.min(
                        calculatedSeconds,
                        maxSeconds
                )
        );
    }

    private String extractErrorMessage(
            Throwable exception
    ) {

        Throwable current = exception;

        while (current.getCause() != null) {
            current = current.getCause();
        }

        String message = current.getMessage();

        if (message == null || message.isBlank()) {
            return current.getClass().getSimpleName();
        }

        return message;
    }
}