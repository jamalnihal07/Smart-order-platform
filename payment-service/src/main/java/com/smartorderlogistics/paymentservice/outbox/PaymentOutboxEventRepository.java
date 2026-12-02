package com.smartorderlogistics.paymentservice.outbox;


import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PaymentOutboxEventRepository
        extends JpaRepository<PaymentOutboxEvent, UUID> {

    @Query("""
            SELECT event
            FROM PaymentOutboxEvent event
            WHERE event.status = :status
              AND event.nextAttemptAt <= :currentTime
            ORDER BY event.createdAt ASC
            """)
    List<PaymentOutboxEvent> findRetryableEvents(
            @Param("status") PaymentOutboxEventStatus status,
            @Param("currentTime") Instant currentTime,
            Pageable pageable
    );

    @Modifying
    @Query("""
            UPDATE PaymentOutboxEvent event
            SET event.status = :processingStatus,
                event.processingStartedAt = :processingStartedAt
            WHERE event.id = :eventId
              AND event.status = :pendingStatus
            """)
    int claimEvent(
            @Param("eventId") UUID eventId,
            @Param("pendingStatus")
            PaymentOutboxEventStatus pendingStatus,
            @Param("processingStatus")
            PaymentOutboxEventStatus processingStatus,
            @Param("processingStartedAt")
            Instant processingStartedAt
    );

    @Modifying
    @Query("""
            UPDATE PaymentOutboxEvent event
            SET event.status = :pendingStatus,
                event.processingStartedAt = null
            WHERE event.status = :processingStatus
              AND event.processingStartedAt < :leaseExpiry
            """)
    int recoverStaleEvents(
            @Param("processingStatus")
            PaymentOutboxEventStatus processingStatus,
            @Param("pendingStatus")
            PaymentOutboxEventStatus pendingStatus,
            @Param("leaseExpiry") Instant leaseExpiry
    );
}
