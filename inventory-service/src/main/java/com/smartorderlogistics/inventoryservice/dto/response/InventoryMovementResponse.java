package com.smartorderlogistics.inventoryservice.dto.response;

import com.smartorderlogistics.inventoryservice.entity.InventoryMovementType;

import java.time.Instant;
import java.util.UUID;

public record InventoryMovementResponse(
        UUID id,
        UUID inventoryId,
        InventoryMovementType movementType,
        Long quantity,
        Long beforeTotalQuantity,
        Long afterTotalQuantity,
        Long beforeReservedQuantity,
        Long afterReservedQuantity,
        Instant createdAt
) {
}