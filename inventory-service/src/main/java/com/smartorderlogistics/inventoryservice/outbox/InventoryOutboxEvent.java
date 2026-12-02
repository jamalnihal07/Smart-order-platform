package com.smartorderlogistics.inventoryservice.outbox;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_outbox_events")
public class InventoryOutboxEvent {

    @Id
    private UUID id;

    @Column(
            name = "event_id",
            nullable = false,
            unique = true
    )
    private UUID eventId;

    @Column(
            name = "event_type",
            nullable = false,
            length = 100
    )
    private String eventType;

    @Column(
            name = "event_version",
            nullable = false
    )
    private int eventVersion;

    @Column(
            name = "aggregate_type",
            nullable = false,
            length = 100
    )
    private String aggregateType;

    @Column(
            name = "aggregate_id",
            nullable = false
    )
    private UUID aggregateId;

    @Column(
            name = "payload",
            nullable = false,
            columnDefinition = "jsonb"
    )
    private String payload;

    @Column(
            name = "occurred_at",
            nullable = false
    )
    private Instant occurredAt;

    @Column(
            name = "created_at",
            nullable = false
    )
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private InventoryOutboxEventStatus status;

    @Column(
            name = "retry_count",
            nullable = false
    )
    private int retryCount;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "processing_started_at")
    private Instant processingStartedAt;

    protected InventoryOutboxEvent() {
    }

    public InventoryOutboxEvent(
            UUID id,
            UUID eventId,
            String eventType,
            int eventVersion,
            String aggregateType,
            UUID aggregateId,
            String payload,
            Instant occurredAt,
            Instant createdAt,
            InventoryOutboxEventStatus status,
            int retryCount,
            Instant nextAttemptAt
    ) {
        this.id = id;
        this.eventId = eventId;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.payload = payload;
        this.occurredAt = occurredAt;
        this.createdAt = createdAt;
        this.status = status;
        this.retryCount = retryCount;
        this.nextAttemptAt = nextAttemptAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public int getEventVersion() {
        return eventVersion;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public UUID getAggregateId() {
        return aggregateId;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public InventoryOutboxEventStatus getStatus() {
        return status;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public Instant getProcessingStartedAt() {
        return processingStartedAt;
    }

    public void markProcessing(Instant startedAt) {
        this.status =
                InventoryOutboxEventStatus.PROCESSING;

        this.processingStartedAt = startedAt;
    }

    public void markPublished(Instant publishedAt) {
        this.status =
                InventoryOutboxEventStatus.PUBLISHED;

        this.publishedAt = publishedAt;

        this.processingStartedAt = null;

        this.lastError = null;
    }

    public void scheduleRetry(
            Instant nextAttemptAt,
            String errorMessage
    ) {
        this.status =
                InventoryOutboxEventStatus.PENDING;

        this.retryCount++;

        this.nextAttemptAt = nextAttemptAt;

        this.lastError = errorMessage;

        this.processingStartedAt = null;
    }

    public void markFailed(String errorMessage) {
        this.status =
                InventoryOutboxEventStatus.FAILED;

        this.retryCount++;

        this.lastError = errorMessage;

        this.processingStartedAt = null;
    }
}