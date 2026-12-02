
package com.smartorderlogistics.paymentservice.outbox;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentOutboxTransactionService {

    private final PaymentOutboxEventRepository outboxRepository;

    public PaymentOutboxTransactionService(
            PaymentOutboxEventRepository outboxRepository
    ) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional
    public boolean claimEvent(
            UUID eventId
    ) {

        int updatedRows =
                outboxRepository.claimEvent(
                        eventId,
                        PaymentOutboxEventStatus.PENDING,
                        PaymentOutboxEventStatus.PROCESSING,
                        Instant.now()
                );

        return updatedRows == 1;
    }

    @Transactional
    public void markPublished(
            PaymentOutboxEvent event
    ) {

        event.markPublished(Instant.now());

        outboxRepository.save(event);
    }

    @Transactional
    public void markForRetry(
            PaymentOutboxEvent event,
            String error,
            Instant nextAttemptAt,
            int retryCount
    ) {

        event.markFailed(
                error,
                nextAttemptAt,
                retryCount
        );

        outboxRepository.save(event);
    }

    @Transactional
    public void markPermanentlyFailed(
            PaymentOutboxEvent event,
            String error
    ) {

        event.markPermanentlyFailed(error);

        outboxRepository.save(event);
    }

    @Transactional
    public int recoverStaleEvents(
            Instant leaseExpiry
    ) {

        return outboxRepository.recoverStaleEvents(
                PaymentOutboxEventStatus.PROCESSING,
                PaymentOutboxEventStatus.PENDING,
                leaseExpiry
        );
    }
}
