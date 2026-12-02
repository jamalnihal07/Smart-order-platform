# Kafka Topic Strategy

## 1. Purpose

This document defines the Kafka topic ownership,
partitioning, key strategy, and consumer-group model
for the Smart Order & Logistics Platform.

---

## 2. Domain Topics

### order-events

Owner:
order-service

Kafka key:
orderId

Events:

- OrderCreated
- OrderConfirmed
- OrderCancelled
- OrderCompleted

Consumers:

- inventory-service
- payment-service
- logistics-service

---

### payment-events

Owner:
payment-service

Kafka key:
orderId

Events:

- PaymentInitiated
- PaymentCompleted
- PaymentFailed
- PaymentRefunded

Consumers:

- order-service

---

### inventory-events

Owner:
inventory-service

Kafka key:
orderId

Events:

- InventoryReserved
- InventoryReservationFailed
- InventoryReleased
- InventoryAdjusted

Consumers:

- order-service

---

### logistics-events

Owner:
logistics-service

Kafka key:
orderId

Events:

- ShipmentCreated
- ShipmentPickedUp
- ShipmentInTransit
- ShipmentDelivered
- ShipmentFailed

Consumers:

- order-service

---

## 3. Consumer Groups

### Inventory

Consumer group:

inventory-service

Consumes:

order-events

Primary events:

- OrderCreated
- OrderCancelled

---

### Payment

Consumer group:

payment-service

Consumes:

order-events

Primary events:

- OrderCreated
- OrderCancelled

---

### Logistics

Consumer group:

logistics-service

Consumes:

order-events

Primary event:

- OrderConfirmed

---

### Order

Consumer groups:

order-service-inventory
order-service-payment
order-service-logistics

Consumes:

- inventory-events
- payment-events
- logistics-events

---

## 4. Key Strategy

Order-related workflow events use:

orderId

as the Kafka message key.

This provides per-order partition affinity and preserves
ordering for events belonging to the same order.

---

## 5. Delivery Model

The platform uses:

At-least-once delivery

Therefore consumers must be idempotent.

---

## 6. Failure Handling

Transient processing failures:

Retry with backoff.

Permanent processing failures:

Publish to DLT.

Malformed/deserialization failures:

Handled through ErrorHandlingDeserializer
and the Kafka error-handling infrastructure.

---

## 7. Event Ownership

Only the service owning the business aggregate
may publish state-change events for that aggregate.

---

## 8. Architectural Rule

Kafka events represent business facts.

They must not expose internal database entities
or internal implementation details of the publishing service.