package com.smartorderlogistics.inventoryservice.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface InventoryOutboxEventRepository
        extends JpaRepository<
        InventoryOutboxEvent,
        UUID> {

    @Query("""
            SELECT event
            FROM InventoryOutboxEvent event
            WHERE event.status = :status
              AND event.nextAttemptAt <= :currentTime
            ORDER BY event.createdAt ASC
            """)
    List<InventoryOutboxEvent> findRetryableEvents(
            InventoryOutboxEventStatus status,
            Instant currentTime,
            Pageable pageable
    );

    @Modifying
    @Query("""
            UPDATE InventoryOutboxEvent event
            SET event.status = :processingStatus,
                event.processingStartedAt = :processingStartedAt
            WHERE event.id = :eventId
              AND event.status = :pendingStatus
            """)
    int claimEvent(
            @Param("eventId") UUID eventId,
            @Param("pendingStatus")
            InventoryOutboxEventStatus pendingStatus,
            @Param("processingStatus")
            InventoryOutboxEventStatus processingStatus,
            @Param("processingStartedAt")
            Instant processingStartedAt
    );

    @Modifying
    @Query("""
            UPDATE InventoryOutboxEvent event
            SET event.status = :pendingStatus,
                event.processingStartedAt = null,
                event.nextAttemptAt = :nextAttemptAt,
                event.lastError = :errorMessage
            WHERE event.status = :processingStatus
              AND event.processingStartedAt < :leaseCutoff
            """)
    int recoverStaleEvents(
            @Param("processingStatus")
            InventoryOutboxEventStatus processingStatus,
            @Param("pendingStatus")
            InventoryOutboxEventStatus pendingStatus,
            @Param("leaseCutoff") Instant leaseCutoff,
            @Param("nextAttemptAt") Instant nextAttemptAt,
            @Param("errorMessage") String errorMessage
    );
}