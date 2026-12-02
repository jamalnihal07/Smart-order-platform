package com.smartorderlogistics.inventoryservice.controller;

import com.smartorderlogistics.inventoryservice.dto.request.AddStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.AdjustStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ConsumeStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.CreateInventoryRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReleaseStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReserveStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.UpdateInventoryStatusRequest;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementPageResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;
import com.smartorderlogistics.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventories")
@RequiredArgsConstructor
@Validated
public class InventoryController {

    private static final int DEFAULT_MOVEMENT_PAGE_SIZE = 20;

    private static final int MAX_MOVEMENT_PAGE_SIZE = 100;

    private static final String IDEMPOTENCY_KEY_HEADER =
            "Idempotency-Key";

    private final InventoryService inventoryService;

    @PostMapping
    public ResponseEntity<InventoryResponse> createInventory(
            @Valid @RequestBody CreateInventoryRequest request) {

        InventoryResponse response =
                inventoryService.createInventory(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<InventoryResponse> getInventoryByProductId(
            @PathVariable UUID productId) {

        InventoryResponse response =
                inventoryService.getInventoryByProductId(productId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/product/{productId}/movements")
    public ResponseEntity<InventoryMovementPageResponse> getMovementHistory(
            @PathVariable UUID productId,

            @RequestParam(defaultValue = "0")
            @Min(
                    value = 0,
                    message = "Page index cannot be negative"
            )
            int page,

            @RequestParam(
                    defaultValue = "20"
            )
            @Min(
                    value = 1,
                    message = "Page size must be at least 1"
            )
            @Max(
                    value = 100,
                    message = "Page size cannot exceed 100"
            )
            int size) {

        InventoryMovementPageResponse response =
                inventoryService.getMovementHistory(
                        productId,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/product/{productId}/stock")
    public ResponseEntity<InventoryResponse> addStock(
            @PathVariable UUID productId,

            @RequestHeader(
                    value = IDEMPOTENCY_KEY_HEADER,
                    required = false
            )
            String idempotencyKey,

            @Valid @RequestBody AddStockRequest request) {

        InventoryResponse response =
                inventoryService.addStock(
                        productId,
                        request,
                        idempotencyKey
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/product/{productId}/reservations")
    public ResponseEntity<InventoryResponse> reserveStock(
            @PathVariable UUID productId,

            @RequestHeader(
                    value = IDEMPOTENCY_KEY_HEADER,
                    required = false
            )
            String idempotencyKey,

            @Valid @RequestBody ReserveStockRequest request) {

        InventoryResponse response =
                inventoryService.reserveStock(
                        productId,
                        request,
                        idempotencyKey
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/product/{productId}/reservations/release")
    public ResponseEntity<InventoryResponse> releaseStock(
            @PathVariable UUID productId,

            @RequestHeader(
                    value = IDEMPOTENCY_KEY_HEADER,
                    required = false
            )
            String idempotencyKey,

            @Valid @RequestBody ReleaseStockRequest request) {

        InventoryResponse response =
                inventoryService.releaseStock(
                        productId,
                        request,
                        idempotencyKey
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/product/{productId}/reservations/consume")
    public ResponseEntity<InventoryResponse> consumeStock(
            @PathVariable UUID productId,

            @RequestHeader(
                    value = IDEMPOTENCY_KEY_HEADER,
                    required = false
            )
            String idempotencyKey,

            @Valid @RequestBody ConsumeStockRequest request) {

        InventoryResponse response =
                inventoryService.consumeStock(
                        productId,
                        request,
                        idempotencyKey
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/product/{productId}/adjustments")
    public ResponseEntity<InventoryResponse> adjustStock(
            @PathVariable UUID productId,

            @RequestHeader(
                    value = IDEMPOTENCY_KEY_HEADER,
                    required = false
            )
            String idempotencyKey,

            @Valid @RequestBody AdjustStockRequest request) {

        InventoryResponse response =
                inventoryService.adjustStock(
                        productId,
                        request,
                        idempotencyKey
                );

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/product/{productId}/status")
    public ResponseEntity<InventoryResponse> updateStatus(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateInventoryStatusRequest request) {

        InventoryResponse response =
                inventoryService.updateStatus(
                        productId,
                        request
                );

        return ResponseEntity.ok(response);
    }
}