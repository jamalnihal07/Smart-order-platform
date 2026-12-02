package com.smartorderlogistics.inventoryservice.service;

import com.smartorderlogistics.inventoryservice.dto.request.AddStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.AdjustStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ConsumeStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.CreateInventoryRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReleaseStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReserveStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.UpdateInventoryStatusRequest;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementPageResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;

import java.util.UUID;

public interface InventoryService {

    InventoryResponse createInventory(
            CreateInventoryRequest request
    );

    InventoryResponse getInventoryByProductId(
            UUID productId
    );

    InventoryMovementPageResponse getMovementHistory(
            UUID productId,
            int page,
            int size
    );

    InventoryResponse addStock(
            UUID productId,
            AddStockRequest request,
            String idempotencyKey
    );

    InventoryResponse reserveStock(
            UUID productId,
            ReserveStockRequest request,
            String idempotencyKey
    );

    InventoryResponse releaseStock(
            UUID productId,
            ReleaseStockRequest request,
            String idempotencyKey
    );

    InventoryResponse consumeStock(
            UUID productId,
            ConsumeStockRequest request,
            String idempotencyKey
    );

    InventoryResponse adjustStock(
            UUID productId,
            AdjustStockRequest request,
            String idempotencyKey
    );

    InventoryResponse updateStatus(
            UUID productId,
            UpdateInventoryStatusRequest request
    );
}