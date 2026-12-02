package com.smartorderlogistics.paymentservice.outbox;


import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
public class PaymentOutboxEvent {

    @Id
    @Column(nullable = false)
    private UUID id;

    @Column(name = "event_id", nullable = false, unique = true)
    private UUID eventId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "event_version", nullable = false)
    private int eventVersion;

    @Column(name = "aggregate_type", nullable = false, length = 100)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;

    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentOutboxEventStatus status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "processing_started_at")
    private Instant processingStartedAt;

    protected PaymentOutboxEvent() {
    }

    public PaymentOutboxEvent(
            UUID id,
            UUID eventId,
            String eventType,
            int eventVersion,
            String aggregateType,
            UUID aggregateId,
            String payload,
            Instant occurredAt,
            Instant createdAt,
            PaymentOutboxEventStatus status,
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

    public PaymentOutboxEventStatus getStatus() {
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

    public void markProcessing(Instant processingStartedAt) {
        this.status = PaymentOutboxEventStatus.PROCESSING;
        this.processingStartedAt = processingStartedAt;
    }

    public void markPublished(Instant publishedAt) {
        this.status = PaymentOutboxEventStatus.PUBLISHED;
        this.publishedAt = publishedAt;
        this.processingStartedAt = null;
        this.lastError = null;
    }

    public void markFailed(
            String error,
            Instant nextAttemptAt,
            int retryCount
    ) {
        this.retryCount = retryCount;
        this.lastError = error;
        this.nextAttemptAt = nextAttemptAt;
        this.processingStartedAt = null;
        this.status = PaymentOutboxEventStatus.PENDING;
    }

    public void markPermanentlyFailed(String error) {
        this.lastError = error;
        this.processingStartedAt = null;
        this.status = PaymentOutboxEventStatus.FAILED;
    }

    public void resetToPending() {
        this.status = PaymentOutboxEventStatus.PENDING;
        this.processingStartedAt = null;
    }
}
