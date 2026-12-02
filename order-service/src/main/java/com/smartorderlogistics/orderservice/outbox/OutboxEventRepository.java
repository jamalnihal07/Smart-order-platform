package com.smartorderlogistics.orderservice.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Query("""
            SELECT event
            FROM OutboxEvent event
            WHERE event.status = :status
              AND event.nextAttemptAt <= :currentTime
            ORDER BY event.createdAt ASC
            """)
    List<OutboxEvent> findRetryableEvents(
            OutboxEventStatus status,
            Instant currentTime,
            Pageable pageable
    );

    @Modifying
    @Transactional
    @Query("""
            UPDATE OutboxEvent event
            SET event.status = :processingStatus,
                event.processingStartedAt = :processingStartedAt
            WHERE event.id = :eventId
              AND event.status = :pendingStatus
            """)
    int claimEvent(
            @Param("eventId") UUID eventId,
            @Param("pendingStatus") OutboxEventStatus pendingStatus,
            @Param("processingStatus") OutboxEventStatus processingStatus,
            @Param("processingStartedAt") Instant processingStartedAt
    );
}