package com.smartorderlogistics.inventoryservice.dto.response;

import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;

import java.time.Instant;
import java.util.UUID;

public record InventoryResponse(

        UUID id,

        UUID productId,

        Long totalQuantity,

        Long reservedQuantity,

        Long availableQuantity,

        InventoryStatus status,

        Long version,

        Instant createdAt,

        Instant updatedAt
) {
}