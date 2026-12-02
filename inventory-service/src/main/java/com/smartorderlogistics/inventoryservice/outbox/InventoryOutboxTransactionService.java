
package com.smartorderlogistics.inventoryservice.outbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class InventoryOutboxTransactionService {

    private final InventoryOutboxEventRepository repository;

    private final InventoryOutboxPublisherProperties properties;

    public InventoryOutboxTransactionService(
            InventoryOutboxEventRepository repository,
            InventoryOutboxPublisherProperties properties
    ) {
        this.repository = repository;
        this.properties = properties;
    }

    @Transactional
    public int claimEvent(
            InventoryOutboxEvent event,
            Instant processingStartedAt
    ) {

        return repository.claimEvent(
                event.getId(),
                InventoryOutboxEventStatus.PENDING,
                InventoryOutboxEventStatus.PROCESSING,
                processingStartedAt
        );
    }

    @Transactional
    public void markPublished(
            InventoryOutboxEvent event
    ) {

        event.markPublished(Instant.now());

        repository.save(event);
    }

    @Transactional
    public void handleFailure(
            InventoryOutboxEvent event,
            Throwable exception
    ) {

        String errorMessage =
                extractErrorMessage(exception);

        int nextRetryCount =
                event.getRetryCount() + 1;

        if (nextRetryCount >=
                properties.getMaxRetries()) {

            event.markFailed(errorMessage);

            repository.save(event);

            return;
        }

        java.time.Duration retryDelay =
                calculateBackoff(nextRetryCount);

        event.scheduleRetry(
                Instant.now().plus(retryDelay),
                errorMessage
        );

        repository.save(event);
    }

    @Transactional
    public int recoverStaleEvents() {

        Instant leaseCutoff =
                Instant.now()
                        .minus(
                                properties
                                        .getProcessingLease()
                        );

        return repository.recoverStaleEvents(
                InventoryOutboxEventStatus.PROCESSING,
                InventoryOutboxEventStatus.PENDING,
                leaseCutoff,
                Instant.now(),
                "Recovered stale outbox processing lease"
        );
    }

    private java.time.Duration calculateBackoff(
            int retryCount
    ) {

        long initialSeconds =
                properties
                        .getInitialBackoff()
                        .toSeconds();

        long maxSeconds =
                properties
                        .getMaxBackoff()
                        .toSeconds();

        long multiplier =
                1L << Math.min(
                        retryCount - 1,
                        30
                );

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

        return java.time.Duration.ofSeconds(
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
