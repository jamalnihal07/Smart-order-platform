package com.smartorderlogistics.inventoryservice.service;

import com.smartorderlogistics.inventoryservice.dto.request.AddStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.AdjustStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ConsumeStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.CreateInventoryRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReleaseStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReserveStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.UpdateInventoryStatusRequest;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementPageResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;
import com.smartorderlogistics.inventoryservice.entity.Inventory;
import com.smartorderlogistics.inventoryservice.entity.InventoryMovement;
import com.smartorderlogistics.inventoryservice.entity.InventoryMovementType;
import com.smartorderlogistics.inventoryservice.entity.InventoryOperation;
import com.smartorderlogistics.inventoryservice.entity.InventoryOperationStatus;
import com.smartorderlogistics.inventoryservice.entity.InventoryOperationType;
import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import com.smartorderlogistics.inventoryservice.exception.IdempotencyConflictException;
import com.smartorderlogistics.inventoryservice.exception.InsufficientReservedStockException;
import com.smartorderlogistics.inventoryservice.exception.InsufficientReservedStockForConsumptionException;
import com.smartorderlogistics.inventoryservice.exception.InsufficientStockException;
import com.smartorderlogistics.inventoryservice.exception.InvalidStockAdjustmentException;
import com.smartorderlogistics.inventoryservice.exception.InventoryAlreadyExistsException;
import com.smartorderlogistics.inventoryservice.exception.InventoryInactiveException;
import com.smartorderlogistics.inventoryservice.exception.InventoryNotFoundException;
import com.smartorderlogistics.inventoryservice.exception.MissingIdempotencyKeyException;
import com.smartorderlogistics.inventoryservice.repository.InventoryMovementRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryOperationRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InventoryServiceImpl implements InventoryService {

    private static final int MAX_MOVEMENT_PAGE_SIZE = 100;

    private static final int MAX_IDEMPOTENCY_KEY_LENGTH = 100;

    private final InventoryRepository inventoryRepository;

    private final InventoryMovementRepository inventoryMovementRepository;

    private final InventoryOperationRepository inventoryOperationRepository;

    private final IdempotencyHashService idempotencyHashService;

    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public InventoryResponse createInventory(
            CreateInventoryRequest request) {

        if (inventoryRepository
                .findByProductId(request.productId())
                .isPresent()) {

            throw new InventoryAlreadyExistsException(
                    request.productId()
            );
        }

        Inventory inventory = Inventory.builder()
                .productId(request.productId())
                .totalQuantity(request.totalQuantity())
                .reservedQuantity(0L)
                .status(InventoryStatus.ACTIVE)
                .build();

        Inventory savedInventory =
                inventoryRepository.save(inventory);

        return toResponse(savedInventory);
    }

    @Override
    public InventoryResponse getInventoryByProductId(
            UUID productId) {

        Inventory inventory =
                inventoryRepository.findByProductId(productId)
                        .orElseThrow(() ->
                                new InventoryNotFoundException(
                                        productId
                                )
                        );

        return toResponse(inventory);
    }

    @Override
    public InventoryMovementPageResponse getMovementHistory(
            UUID productId,
            int page,
            int size) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page index cannot be negative"
            );
        }

        if (size < 1 || size > MAX_MOVEMENT_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and "
                            + MAX_MOVEMENT_PAGE_SIZE
            );
        }

        Inventory inventory =
                inventoryRepository.findByProductId(productId)
                        .orElseThrow(() ->
                                new InventoryNotFoundException(
                                        productId
                                )
                        );

        Page<InventoryMovement> movementPage =
                inventoryMovementRepository
                        .findAllByInventoryIdOrderByCreatedAtDesc(
                                inventory.getId(),
                                PageRequest.of(page, size)
                        );

        return new InventoryMovementPageResponse(
                movementPage.getContent()
                        .stream()
                        .map(this::toMovementResponse)
                        .toList(),
                movementPage.getNumber(),
                movementPage.getSize(),
                movementPage.getTotalElements(),
                movementPage.getTotalPages(),
                movementPage.isFirst(),
                movementPage.isLast()
        );
    }

    @Override
    @Transactional
    public InventoryResponse addStock(
            UUID productId,
            AddStockRequest request,
            String idempotencyKey) {

        return executeIdempotent(
                productId,
                InventoryOperationType.ADD_STOCK,
                request,
                idempotencyKey,
                inventory -> {

                    validateActiveInventory(inventory);

                    long beforeTotal =
                            inventory.getTotalQuantity();

                    long beforeReserved =
                            inventory.getReservedQuantity();

                    long afterTotal =
                            Math.addExact(
                                    beforeTotal,
                                    request.quantity()
                            );

                    inventory.setTotalQuantity(afterTotal);

                    Inventory savedInventory =
                            inventoryRepository.save(inventory);

                    recordMovement(
                            savedInventory,
                            InventoryMovementType.STOCK_ADDED,
                            request.quantity(),
                            beforeTotal,
                            afterTotal,
                            beforeReserved,
                            savedInventory.getReservedQuantity()
                    );

                    return toResponse(savedInventory);
                }
        );
    }

    @Override
    @Transactional
    public InventoryResponse reserveStock(
            UUID productId,
            ReserveStockRequest request,
            String idempotencyKey) {

        return executeIdempotent(
                productId,
                InventoryOperationType.RESERVE_STOCK,
                request,
                idempotencyKey,
                inventory -> {

                    validateActiveInventory(inventory);

                    long availableQuantity =
                            inventory.getAvailableQuantity();

                    if (availableQuantity < request.quantity()) {

                        throw new InsufficientStockException(
                                productId,
                                request.quantity(),
                                availableQuantity
                        );
                    }

                    long beforeTotal =
                            inventory.getTotalQuantity();

                    long beforeReserved =
                            inventory.getReservedQuantity();

                    long afterReserved =
                            Math.addExact(
                                    beforeReserved,
                                    request.quantity()
                            );

                    inventory.setReservedQuantity(afterReserved);

                    Inventory savedInventory =
                            inventoryRepository.save(inventory);

                    recordMovement(
                            savedInventory,
                            InventoryMovementType.STOCK_RESERVED,
                            request.quantity(),
                            beforeTotal,
                            savedInventory.getTotalQuantity(),
                            beforeReserved,
                            afterReserved
                    );

                    return toResponse(savedInventory);
                }
        );
    }

    @Override
    @Transactional
    public InventoryResponse releaseStock(
            UUID productId,
            ReleaseStockRequest request,
            String idempotencyKey) {

        return executeIdempotent(
                productId,
                InventoryOperationType.RELEASE_STOCK,
                request,
                idempotencyKey,
                inventory -> {

                    long beforeTotal =
                            inventory.getTotalQuantity();

                    long beforeReserved =
                            inventory.getReservedQuantity();

                    if (beforeReserved < request.quantity()) {

                        throw new InsufficientReservedStockException(
                                productId,
                                request.quantity(),
                                beforeReserved
                        );
                    }

                    long afterReserved =
                            beforeReserved - request.quantity();

                    inventory.setReservedQuantity(afterReserved);

                    Inventory savedInventory =
                            inventoryRepository.save(inventory);

                    recordMovement(
                            savedInventory,
                            InventoryMovementType.STOCK_RELEASED,
                            request.quantity(),
                            beforeTotal,
                            savedInventory.getTotalQuantity(),
                            beforeReserved,
                            afterReserved
                    );

                    return toResponse(savedInventory);
                }
        );
    }

    @Override
    @Transactional
    public InventoryResponse consumeStock(
            UUID productId,
            ConsumeStockRequest request,
            String idempotencyKey) {

        return executeIdempotent(
                productId,
                InventoryOperationType.CONSUME_STOCK,
                request,
                idempotencyKey,
                inventory -> {

                    long beforeTotal =
                            inventory.getTotalQuantity();

                    long beforeReserved =
                            inventory.getReservedQuantity();

                    if (beforeReserved < request.quantity()) {

                        throw new InsufficientReservedStockForConsumptionException(
                                productId,
                                request.quantity(),
                                beforeReserved
                        );
                    }

                    long afterTotal =
                            beforeTotal - request.quantity();

                    long afterReserved =
                            beforeReserved - request.quantity();

                    inventory.setTotalQuantity(afterTotal);
                    inventory.setReservedQuantity(afterReserved);

                    Inventory savedInventory =
                            inventoryRepository.save(inventory);

                    recordMovement(
                            savedInventory,
                            InventoryMovementType.STOCK_CONSUMED,
                            request.quantity(),
                            beforeTotal,
                            afterTotal,
                            beforeReserved,
                            afterReserved
                    );

                    return toResponse(savedInventory);
                }
        );
    }

    @Override
    @Transactional
    public InventoryResponse adjustStock(
            UUID productId,
            AdjustStockRequest request,
            String idempotencyKey) {

        return executeIdempotent(
                productId,
                InventoryOperationType.ADJUST_STOCK,
                request,
                idempotencyKey,
                inventory -> {

                    validateActiveInventory(inventory);

                    long beforeTotal =
                            inventory.getTotalQuantity();

                    long beforeReserved =
                            inventory.getReservedQuantity();

                    long requestedTotal =
                            request.totalQuantity();

                    if (requestedTotal < beforeReserved) {

                        throw new InvalidStockAdjustmentException(
                                productId,
                                requestedTotal,
                                beforeReserved
                        );
                    }

                    if (requestedTotal == beforeTotal) {
                        return toResponse(inventory);
                    }

                    long movementQuantity =
                            Math.abs(
                                    requestedTotal - beforeTotal
                            );

                    inventory.setTotalQuantity(requestedTotal);

                    Inventory savedInventory =
                            inventoryRepository.save(inventory);

                    recordMovement(
                            savedInventory,
                            InventoryMovementType.STOCK_ADJUSTED,
                            movementQuantity,
                            beforeTotal,
                            requestedTotal,
                            beforeReserved,
                            savedInventory.getReservedQuantity()
                    );

                    return toResponse(savedInventory);
                }
        );
    }

    @Override
    @Transactional
    public InventoryResponse updateStatus(
            UUID productId,
            UpdateInventoryStatusRequest request) {

        Inventory inventory =
                inventoryRepository
                        .findByProductIdForUpdate(productId)
                        .orElseThrow(() ->
                                new InventoryNotFoundException(
                                        productId
                                )
                        );

        if (inventory.getStatus() == request.status()) {
            return toResponse(inventory);
        }

        inventory.setStatus(request.status());

        Inventory savedInventory =
                inventoryRepository.save(inventory);

        return toResponse(savedInventory);
    }

    private InventoryResponse executeIdempotent(
            UUID productId,
            InventoryOperationType operationType,
            Object request,
            String rawIdempotencyKey,
            Function<Inventory, InventoryResponse> mutation) {

        String idempotencyKey =
                normalizeIdempotencyKey(rawIdempotencyKey);

        String requestHash =
                idempotencyHashService.generateHash(request);

        UUID operationId =
                UUID.randomUUID();

        int inserted =
                inventoryOperationRepository.tryCreateOperation(
                        operationId,
                        idempotencyKey,
                        operationType.name(),
                        productId,
                        requestHash
                );

        if (inserted == 0) {

            InventoryOperation existingOperation =
                    inventoryOperationRepository
                            .findByIdempotencyKey(idempotencyKey)
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Idempotency operation could not be found"
                                    )
                            );

            validateExistingOperation(
                    existingOperation,
                    operationType,
                    productId,
                    requestHash
            );

            if (existingOperation.getStatus()
                    == InventoryOperationStatus.PROCESSING) {

                throw new IdempotencyConflictException(
                        "The idempotent operation is currently being processed"
                );
            }

            return deserializeResponse(
                    existingOperation.getResponseData()
            );
        }

        Inventory inventory =
                inventoryRepository
                        .findByProductIdForUpdate(productId)
                        .orElseThrow(() ->
                                new InventoryNotFoundException(
                                        productId
                                )
                        );

        InventoryResponse response =
                mutation.apply(inventory);

        InventoryOperation operation =
                inventoryOperationRepository
                        .findById(operationId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Created idempotency operation could not be loaded"
                                )
                        );

        operation.setResponseData(
                serializeResponse(response)
        );

        operation.setStatus(
                InventoryOperationStatus.COMPLETED
        );

        operation.setCompletedAt(
                Instant.now()
        );

        inventoryOperationRepository.save(operation);

        return response;
    }

    private void validateExistingOperation(
            InventoryOperation operation,
            InventoryOperationType requestedOperationType,
            UUID requestedProductId,
            String requestedRequestHash) {

        boolean sameOperationType =
                operation.getOperationType()
                        == requestedOperationType;

        boolean sameProduct =
                operation.getProductId()
                        .equals(requestedProductId);

        boolean sameRequest =
                operation.getRequestHash()
                        .equals(requestedRequestHash);

        if (!sameOperationType
                || !sameProduct
                || !sameRequest) {

            throw new IdempotencyConflictException(
                    "Idempotency key has already been used for a different request"
            );
        }
    }

    private String normalizeIdempotencyKey(
            String rawIdempotencyKey) {

        if (rawIdempotencyKey == null
                || rawIdempotencyKey.isBlank()) {

            throw new MissingIdempotencyKeyException(
                    "Idempotency-Key header is required"
            );
        }

        String idempotencyKey =
                rawIdempotencyKey.trim();

        if (idempotencyKey.length()
                > MAX_IDEMPOTENCY_KEY_LENGTH) {

            throw new IllegalArgumentException(
                    "Idempotency-Key cannot exceed "
                            + MAX_IDEMPOTENCY_KEY_LENGTH
                            + " characters"
            );
        }

        return idempotencyKey;
    }

    private String serializeResponse(
            InventoryResponse response) {

        try {
            return objectMapper.writeValueAsString(response);

        } catch (JacksonException exception) {

            throw new IllegalStateException(
                    "Unable to serialize idempotency response",
                    exception
            );
        }
    }

    private InventoryResponse deserializeResponse(
            String responseData) {

        if (responseData == null
                || responseData.isBlank()) {

            throw new IllegalStateException(
                    "Completed idempotency operation has no stored response"
            );
        }

        try {
            return objectMapper.readValue(
                    responseData,
                    InventoryResponse.class
            );

        } catch (JacksonException exception) {

            throw new IllegalStateException(
                    "Unable to deserialize stored idempotency response",
                    exception
            );
        }
    }

    private void validateActiveInventory(
            Inventory inventory) {

        if (inventory.getStatus()
                != InventoryStatus.ACTIVE) {

            throw new InventoryInactiveException(
                    inventory.getProductId()
            );
        }
    }

    private void recordMovement(
            Inventory inventory,
            InventoryMovementType movementType,
            long quantity,
            long beforeTotalQuantity,
            long afterTotalQuantity,
            long beforeReservedQuantity,
            long afterReservedQuantity) {

        InventoryMovement movement =
                InventoryMovement.builder()
                        .inventoryId(inventory.getId())
                        .movementType(movementType)
                        .quantity(quantity)
                        .beforeTotalQuantity(
                                beforeTotalQuantity
                        )
                        .afterTotalQuantity(
                                afterTotalQuantity
                        )
                        .beforeReservedQuantity(
                                beforeReservedQuantity
                        )
                        .afterReservedQuantity(
                                afterReservedQuantity
                        )
                        .build();

        inventoryMovementRepository.save(movement);
    }

    private InventoryResponse toResponse(
            Inventory inventory) {

        return new InventoryResponse(
                inventory.getId(),
                inventory.getProductId(),
                inventory.getTotalQuantity(),
                inventory.getReservedQuantity(),
                inventory.getAvailableQuantity(),
                inventory.getStatus(),
                inventory.getVersion(),
                inventory.getCreatedAt(),
                inventory.getUpdatedAt()
        );
    }

    private InventoryMovementResponse toMovementResponse(
            InventoryMovement movement) {

        return new InventoryMovementResponse(
                movement.getId(),
                movement.getInventoryId(),
                movement.getMovementType(),
                movement.getQuantity(),
                movement.getBeforeTotalQuantity(),
                movement.getAfterTotalQuantity(),
                movement.getBeforeReservedQuantity(),
                movement.getAfterReservedQuantity(),
                movement.getCreatedAt()
        );
    }
}