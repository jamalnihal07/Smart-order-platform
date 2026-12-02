package com.smartorderlogistics.inventoryservice.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AdjustStockRequest(

        @NotNull(message = "Total quantity is required")
        @Min(value = 0, message = "Total quantity cannot be negative")
        Long totalQuantity
) {
}