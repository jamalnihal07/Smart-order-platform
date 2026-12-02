package com.smartorderlogistics.inventoryservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_movements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryMovement {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "inventory_id", nullable = false, updatable = false)
    private UUID inventoryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30, updatable = false)
    private InventoryMovementType movementType;

    @Column(name = "quantity", nullable = false, updatable = false)
    private Long quantity;

    @Column(name = "before_total_quantity", nullable = false, updatable = false)
    private Long beforeTotalQuantity;

    @Column(name = "after_total_quantity", nullable = false, updatable = false)
    private Long afterTotalQuantity;

    @Column(name = "before_reserved_quantity", nullable = false, updatable = false)
    private Long beforeReservedQuantity;

    @Column(name = "after_reserved_quantity", nullable = false, updatable = false)
    private Long afterReservedQuantity;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {

        if (id == null) {
            id = UUID.randomUUID();
        }

        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}