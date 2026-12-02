package com.smartorderlogistics.orderservice.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface ProcessedEventRepository
        extends JpaRepository<ProcessedEvent, UUID> {

    @Modifying
    @Query(
            value = """
                    INSERT INTO processed_events (
                        id,
                        event_id,
                        event_type,
                        aggregate_id,
                        processed_at,
                        created_at
                    )
                    VALUES (
                        :id,
                        :eventId,
                        :eventType,
                        :aggregateId,
                        :processedAt,
                        :createdAt
                    )
                    ON CONFLICT (event_id) DO NOTHING
                    """,
            nativeQuery = true
    )
    int tryMarkProcessed(
            @Param("id")
            UUID id,

            @Param("eventId")
            UUID eventId,

            @Param("eventType")
            String eventType,

            @Param("aggregateId")
            UUID aggregateId,

            @Param("processedAt")
            Instant processedAt,

            @Param("createdAt")
            Instant createdAt
    );
}