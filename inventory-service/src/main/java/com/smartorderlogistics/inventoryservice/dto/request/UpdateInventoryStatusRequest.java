package com.smartorderlogistics.inventoryservice.dto.request;

import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateInventoryStatusRequest(

        @NotNull(message = "Inventory status is required")
        InventoryStatus status
) {
}