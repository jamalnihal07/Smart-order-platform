
package com.smartorderlogistics.paymentservice.outbox;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.smartorderlogistics.paymentservice.kafka.PaymentEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Component
public class PaymentOutboxPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(
                    PaymentOutboxPublisher.class
            );

    private final PaymentOutboxEventRepository outboxRepository;

    private final PaymentEventPublisher eventPublisher;

    private final PaymentOutboxTransactionService
            transactionService;

    private final int batchSize;

    private final int maxRetries;

    private final Duration initialBackoff;

    private final Duration maxBackoff;

    private final Duration processingLease;

    public PaymentOutboxPublisher(
            PaymentOutboxEventRepository outboxRepository,
            PaymentEventPublisher eventPublisher,
            PaymentOutboxTransactionService transactionService,
            @Value("${payment.outbox.publisher.batch-size:100}")
            int batchSize,
            @Value("${payment.outbox.publisher.max-retries:10}")
            int maxRetries,
            @Value("${payment.outbox.publisher.initial-backoff:2s}")
            Duration initialBackoff,
            @Value("${payment.outbox.publisher.max-backoff:60s}")
            Duration maxBackoff,
            @Value("${payment.outbox.publisher.processing-lease:5m}")
            Duration processingLease
    ) {
        this.outboxRepository = outboxRepository;
        this.eventPublisher = eventPublisher;
        this.transactionService = transactionService;
        this.batchSize = batchSize;
        this.maxRetries = maxRetries;
        this.initialBackoff = initialBackoff;
        this.maxBackoff = maxBackoff;
        this.processingLease = processingLease;
    }

    @Scheduled(
            fixedDelayString =
                    "${payment.outbox.publisher.fixed-delay:1000}"
    )
    public void publishPendingEvents() {

        recoverStaleEvents();

        Instant now = Instant.now();

        List<PaymentOutboxEvent> events =
                outboxRepository.findRetryableEvents(
                        PaymentOutboxEventStatus.PENDING,
                        now,
                        PageRequest.of(
                                0,
                                batchSize
                        )
                );

        for (PaymentOutboxEvent event : events) {

            boolean claimed =
                    transactionService.claimEvent(
                            event.getId()
                    );

            if (!claimed) {
                continue;
            }

            publishClaimedEvent(event);
        }
    }

    private void publishClaimedEvent(
            PaymentOutboxEvent event
    ) {

        try {

            eventPublisher.publish(event);

            transactionService.markPublished(event);

            log.info(
                    "Payment outbox event published. " +
                    "eventId={}, eventType={}, paymentId={}",
                    event.getEventId(),
                    event.getEventType(),
                    event.getAggregateId()
            );

        } catch (Exception exception) {

            handlePublishFailure(
                    event,
                    exception
            );
        }
    }

    private void handlePublishFailure(
            PaymentOutboxEvent event,
            Exception exception
    ) {

        int nextRetryCount =
                event.getRetryCount() + 1;

        String error =
                extractErrorMessage(exception);

        if (nextRetryCount > maxRetries) {

            transactionService.markPermanentlyFailed(
                    event,
                    error
            );

            log.error(
                    "Payment outbox event permanently failed. " +
                    "eventId={}, eventType={}, retryCount={}",
                    event.getEventId(),
                    event.getEventType(),
                    nextRetryCount,
                    exception
            );

            return;
        }

        Duration backoff =
                calculateBackoff(nextRetryCount);

        Instant nextAttemptAt =
                Instant.now().plus(backoff);

        transactionService.markForRetry(
                event,
                error,
                nextAttemptAt,
                nextRetryCount
        );

        log.warn(
                "Payment outbox event publish failed. " +
                "eventId={}, eventType={}, retryCount={}, " +
                "nextAttemptAt={}",
                event.getEventId(),
                event.getEventType(),
                nextRetryCount,
                nextAttemptAt,
                exception
        );
    }

    private void recoverStaleEvents() {

        Instant leaseExpiry =
                Instant.now().minus(processingLease);

        int recovered =
                transactionService.recoverStaleEvents(
                        leaseExpiry
                );

        if (recovered > 0) {

            log.warn(
                    "Recovered {} stale payment outbox events",
                    recovered
            );
        }
    }

    private Duration calculateBackoff(
            int retryCount
    ) {

        long multiplier =
                1L << Math.min(
                        retryCount - 1,
                        30
                );

        Duration calculated =
                initialBackoff.multipliedBy(
                        multiplier
                );

        if (calculated.compareTo(maxBackoff) > 0) {
            return maxBackoff;
        }

        return calculated;
    }

    private String extractErrorMessage(
            Exception exception
    ) {

        Throwable current = exception;

        while (current.getCause() != null) {
            current = current.getCause();
        }

        String message =
                current.getMessage();

        if (message == null || message.isBlank()) {
            return current
                    .getClass()
                    .getSimpleName();
        }

        return message;
    }
}
