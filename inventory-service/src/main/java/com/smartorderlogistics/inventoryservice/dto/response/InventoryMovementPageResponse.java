package com.smartorderlogistics.inventoryservice.dto.response;

import java.util.List;

public record InventoryMovementPageResponse(
        List<InventoryMovementResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}