package com.smartorderlogistics.inventoryservice.service;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.smartorderlogistics.inventoryservice.dto.request.AddStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.AdjustStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ConsumeStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.CreateInventoryRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReleaseStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReserveStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.UpdateInventoryStatusRequest;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementPageResponse;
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

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceImplTest {

    private static final String IDEMPOTENCY_KEY =
            "test-idempotency-key";

    private static final String REQUEST_HASH =
            "test-request-hash";

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private InventoryMovementRepository inventoryMovementRepository;

    @Mock
    private InventoryOperationRepository inventoryOperationRepository;

    @Mock
    private IdempotencyHashService idempotencyHashService;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    private UUID productId;
    private UUID inventoryId;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        inventoryId = UUID.randomUUID();
    }

    // =========================================================
    // CREATE INVENTORY
    // =========================================================

    @Test
    void createInventory_shouldCreateInventory() {

        CreateInventoryRequest request =
                new CreateInventoryRequest(productId, 100L);

        Inventory inventory = buildInventory(
                100L,
                0L,
                InventoryStatus.ACTIVE
        );

        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.empty());

        when(inventoryRepository.save(any(Inventory.class)))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.createInventory(request);

        assertNotNull(response);
        assertEquals(productId, response.productId());
        assertEquals(100L, response.totalQuantity());
        assertEquals(0L, response.reservedQuantity());
        assertEquals(100L, response.availableQuantity());
        assertEquals(InventoryStatus.ACTIVE, response.status());

        verify(inventoryRepository).save(any(Inventory.class));

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));
    }

    @Test
    void createInventory_shouldRejectDuplicateProduct() {

        CreateInventoryRequest request =
                new CreateInventoryRequest(productId, 100L);

        when(inventoryRepository.findByProductId(productId))
                .thenReturn(
                        Optional.of(
                                buildInventory(
                                        100L,
                                        0L,
                                        InventoryStatus.ACTIVE
                                )
                        )
                );

        assertThrows(
                InventoryAlreadyExistsException.class,
                () -> inventoryService.createInventory(request)
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));
    }

    // =========================================================
    // GET INVENTORY
    // =========================================================

    @Test
    void getInventoryByProductId_shouldReturnInventory() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.of(inventory));

        InventoryResponse response =
                inventoryService.getInventoryByProductId(productId);

        assertEquals(productId, response.productId());
        assertEquals(100L, response.totalQuantity());
        assertEquals(20L, response.reservedQuantity());
        assertEquals(80L, response.availableQuantity());
    }

    @Test
    void getInventoryByProductId_shouldThrowWhenNotFound() {

        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.empty());

        assertThrows(
                InventoryNotFoundException.class,
                () -> inventoryService.getInventoryByProductId(productId)
        );
    }

    // =========================================================
    // MOVEMENT HISTORY
    // =========================================================

    @Test
    void getMovementHistory_shouldReturnPaginatedMovements() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        InventoryMovement movement1 =
                buildMovement(
                        10L,
                        InventoryMovementType.STOCK_ADDED
                );

        InventoryMovement movement2 =
                buildMovement(
                        20L,
                        InventoryMovementType.STOCK_RESERVED
                );

        Page<InventoryMovement> movementPage =
                new PageImpl<>(
                        List.of(movement1, movement2),
                        PageRequest.of(1, 20),
                        42
                );

        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.of(inventory));

        when(
                inventoryMovementRepository
                        .findAllByInventoryIdOrderByCreatedAtDesc(
                                eq(inventoryId),
                                any(Pageable.class)
                        )
        ).thenReturn(movementPage);

        InventoryMovementPageResponse response =
                inventoryService.getMovementHistory(
                        productId,
                        1,
                        20
                );

        assertNotNull(response);
        assertEquals(2, response.content().size());
        assertEquals(1, response.page());
        assertEquals(20, response.size());
        assertEquals(42, response.totalElements());
        assertEquals(3, response.totalPages());
        assertFalse(response.first());
        assertFalse(response.last());

        verify(inventoryMovementRepository)
                .findAllByInventoryIdOrderByCreatedAtDesc(
                        eq(inventoryId),
                        eq(PageRequest.of(1, 20))
                );
    }

    @Test
    void getMovementHistory_shouldReturnEmptyPageWhenNoMovementsExist() {

        Inventory inventory = buildInventory(
                100L,
                0L,
                InventoryStatus.ACTIVE
        );

        Page<InventoryMovement> emptyPage =
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(0, 20),
                        0
                );

        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.of(inventory));

        when(
                inventoryMovementRepository
                        .findAllByInventoryIdOrderByCreatedAtDesc(
                                eq(inventoryId),
                                any(Pageable.class)
                        )
        ).thenReturn(emptyPage);

        InventoryMovementPageResponse response =
                inventoryService.getMovementHistory(
                        productId,
                        0,
                        20
                );

        assertNotNull(response);
        assertTrue(response.content().isEmpty());
        assertEquals(0, response.page());
        assertEquals(20, response.size());
        assertEquals(0, response.totalElements());
        assertEquals(0, response.totalPages());
        assertTrue(response.first());
        assertTrue(response.last());
    }

    @Test
    void getMovementHistory_shouldRejectNegativePage() {

        assertThrows(
                IllegalArgumentException.class,
                () -> inventoryService.getMovementHistory(
                        productId,
                        -1,
                        20
                )
        );

        verify(inventoryRepository, never())
                .findByProductId(any(UUID.class));

        verify(inventoryMovementRepository, never())
                .findAllByInventoryIdOrderByCreatedAtDesc(
                        any(UUID.class),
                        any(Pageable.class)
                );
    }

    @Test
    void getMovementHistory_shouldRejectZeroPageSize() {

        assertThrows(
                IllegalArgumentException.class,
                () -> inventoryService.getMovementHistory(
                        productId,
                        0,
                        0
                )
        );

        verify(inventoryRepository, never())
                .findByProductId(any(UUID.class));
    }

    @Test
    void getMovementHistory_shouldRejectPageSizeGreaterThan100() {

        assertThrows(
                IllegalArgumentException.class,
                () -> inventoryService.getMovementHistory(
                        productId,
                        0,
                        101
                )
        );

        verify(inventoryRepository, never())
                .findByProductId(any(UUID.class));
    }

    @Test
    void getMovementHistory_shouldAllowMaximumPageSize() {

        Inventory inventory = buildInventory(
                100L,
                0L,
                InventoryStatus.ACTIVE
        );

        Page<InventoryMovement> movementPage =
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(0, 100),
                        0
                );

        when(inventoryRepository.findByProductId(productId))
                .thenReturn(Optional.of(inventory));

        when(
                inventoryMovementRepository
                        .findAllByInventoryIdOrderByCreatedAtDesc(
                                eq(inventoryId),
                                eq(PageRequest.of(0, 100))
                        )
        ).thenReturn(movementPage);

        InventoryMovementPageResponse response =
                inventoryService.getMovementHistory(
                        productId,
                        0,
                        100
                );

        assertEquals(100, response.size());

        verify(inventoryMovementRepository)
                .findAllByInventoryIdOrderByCreatedAtDesc(
                        eq(inventoryId),
                        eq(PageRequest.of(0, 100))
                );
    }

    // =========================================================
    // ADD STOCK
    // =========================================================

    @Test
    void addStock_shouldIncreaseTotalQuantity() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.addStock(
                        productId,
                        new AddStockRequest(50L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(150L, response.totalQuantity());
        assertEquals(20L, response.reservedQuantity());
        assertEquals(130L, response.availableQuantity());

        verify(inventoryMovementRepository)
                .save(any(InventoryMovement.class));
    }

    @Test
    void addStock_shouldRequireIdempotencyKey() {

        assertThrows(
                MissingIdempotencyKeyException.class,
                () -> inventoryService.addStock(
                        productId,
                        new AddStockRequest(50L),
                        null
                )
        );

        verify(
                inventoryRepository,
                never()
        ).findByProductIdForUpdate(any(UUID.class));
    }

    // =========================================================
    // RESERVE STOCK
    // =========================================================

    @Test
    void reserveStock_shouldIncreaseReservedQuantity() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(30L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(100L, response.totalQuantity());
        assertEquals(50L, response.reservedQuantity());
        assertEquals(50L, response.availableQuantity());

        verify(inventoryMovementRepository)
                .save(any(InventoryMovement.class));
    }

    @Test
    void reserveStock_shouldRejectWhenInsufficientAvailableStock() {

        Inventory inventory = buildInventory(
                100L,
                80L,
                InventoryStatus.ACTIVE
        );

        prepareIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        assertThrows(
                InsufficientStockException.class,
                () -> inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(30L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));
    }

    // =========================================================
    // RELEASE STOCK
    // =========================================================

    @Test
    void releaseStock_shouldDecreaseReservedQuantity() {

        Inventory inventory = buildInventory(
                100L,
                40L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.releaseStock(
                        productId,
                        new ReleaseStockRequest(15L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(100L, response.totalQuantity());
        assertEquals(25L, response.reservedQuantity());
        assertEquals(75L, response.availableQuantity());

        verify(inventoryMovementRepository)
                .save(any(InventoryMovement.class));
    }

    @Test
    void releaseStock_shouldRejectWhenInsufficientReservedStock() {

        Inventory inventory = buildInventory(
                100L,
                10L,
                InventoryStatus.ACTIVE
        );

        prepareIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        assertThrows(
                InsufficientReservedStockException.class,
                () -> inventoryService.releaseStock(
                        productId,
                        new ReleaseStockRequest(20L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));
    }

    // =========================================================
    // CONSUME STOCK
    // =========================================================

    @Test
    void consumeStock_shouldDecreaseTotalAndReservedQuantity() {

        Inventory inventory = buildInventory(
                100L,
                40L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.consumeStock(
                        productId,
                        new ConsumeStockRequest(25L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(75L, response.totalQuantity());
        assertEquals(15L, response.reservedQuantity());
        assertEquals(60L, response.availableQuantity());

        verify(inventoryMovementRepository)
                .save(any(InventoryMovement.class));
    }

    @Test
    void consumeStock_shouldRejectWhenInsufficientReservedStock() {

        Inventory inventory = buildInventory(
                100L,
                10L,
                InventoryStatus.ACTIVE
        );

        prepareIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        assertThrows(
                InsufficientReservedStockForConsumptionException.class,
                () -> inventoryService.consumeStock(
                        productId,
                        new ConsumeStockRequest(20L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));
    }

    // =========================================================
    // ADJUST STOCK
    // =========================================================

    @Test
    void adjustStock_shouldIncreaseTotalQuantity() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.adjustStock(
                        productId,
                        new AdjustStockRequest(150L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(150L, response.totalQuantity());
        assertEquals(20L, response.reservedQuantity());
        assertEquals(130L, response.availableQuantity());

        verify(inventoryMovementRepository)
                .save(any(InventoryMovement.class));
    }

    @Test
    void adjustStock_shouldRejectTotalBelowReservedQuantity() {

        Inventory inventory = buildInventory(
                100L,
                80L,
                InventoryStatus.ACTIVE
        );

        prepareIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        assertThrows(
                InvalidStockAdjustmentException.class,
                () -> inventoryService.adjustStock(
                        productId,
                        new AdjustStockRequest(70L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));
    }

    @Test
    void adjustStock_shouldNotCreateMovementWhenQuantityIsUnchanged() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        InventoryResponse response =
                inventoryService.adjustStock(
                        productId,
                        new AdjustStockRequest(100L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(100L, response.totalQuantity());
        assertEquals(20L, response.reservedQuantity());

        verify(inventoryRepository, never())
                .save(any(Inventory.class));

        verify(inventoryMovementRepository, never())
                .save(any(InventoryMovement.class));
    }

    // =========================================================
    // STATUS
    // =========================================================

    @Test
    void updateStatus_shouldChangeStatus() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.updateStatus(
                        productId,
                        new UpdateInventoryStatusRequest(
                                InventoryStatus.INACTIVE
                        )
                );

        assertEquals(
                InventoryStatus.INACTIVE,
                response.status()
        );

        verify(inventoryRepository)
                .save(inventory);
    }

    @Test
    void updateStatus_shouldBeIdempotentWhenStatusIsUnchanged() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        InventoryResponse response =
                inventoryService.updateStatus(
                        productId,
                        new UpdateInventoryStatusRequest(
                                InventoryStatus.ACTIVE
                        )
                );

        assertEquals(
                InventoryStatus.ACTIVE,
                response.status()
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));
    }

    // =========================================================
    // INACTIVE INVENTORY
    // =========================================================

    @Test
    void addStock_shouldRejectInactiveInventory() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.INACTIVE
        );

        prepareIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        assertThrows(
                InventoryInactiveException.class,
                () -> inventoryService.addStock(
                        productId,
                        new AddStockRequest(20L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));
    }

    @Test
    void reserveStock_shouldRejectInactiveInventory() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.INACTIVE
        );

        prepareIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        assertThrows(
                InventoryInactiveException.class,
                () -> inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(20L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));
    }

    @Test
    void adjustStock_shouldRejectInactiveInventory() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.INACTIVE
        );

        prepareIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        assertThrows(
                InventoryInactiveException.class,
                () -> inventoryService.adjustStock(
                        productId,
                        new AdjustStockRequest(120L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(inventoryRepository, never())
                .save(any(Inventory.class));
    }

    @Test
    void releaseStock_shouldAllowInactiveInventory() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.INACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.releaseStock(
                        productId,
                        new ReleaseStockRequest(10L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(10L, response.reservedQuantity());

        verify(inventoryRepository)
                .save(inventory);

        verify(inventoryMovementRepository)
                .save(any(InventoryMovement.class));
    }

    @Test
    void consumeStock_shouldAllowInactiveInventory() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.INACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        InventoryResponse response =
                inventoryService.consumeStock(
                        productId,
                        new ConsumeStockRequest(10L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(90L, response.totalQuantity());
        assertEquals(10L, response.reservedQuantity());

        verify(inventoryRepository)
                .save(inventory);

        verify(inventoryMovementRepository)
                .save(any(InventoryMovement.class));
    }

    // =========================================================
    // IDEMPOTENCY
    // =========================================================

    @Test
    void addStock_shouldReturnStoredResponseForSameIdempotencyKey() {

        InventoryResponse storedResponse =
                buildResponse(
                        100L,
                        20L,
                        InventoryStatus.ACTIVE
                );

        InventoryOperation operation =
                buildCompletedOperation(
                        InventoryOperationType.ADD_STOCK,
                        storedResponse
                );

        when(
                idempotencyHashService.generateHash(any())
        ).thenReturn(REQUEST_HASH);

        when(
                inventoryOperationRepository.tryCreateOperation(
                        any(UUID.class),
                        eq(IDEMPOTENCY_KEY),
                        eq(InventoryOperationType.ADD_STOCK.name()),
                        eq(productId),
                        eq(REQUEST_HASH)
                )
        ).thenReturn(0);

        when(
                inventoryOperationRepository.findByIdempotencyKey(
                        IDEMPOTENCY_KEY
                )
        ).thenReturn(Optional.of(operation));

        String responseJson = "stored-response";

        when(objectMapper.readValue(
                responseJson,
                InventoryResponse.class
        )).thenReturn(storedResponse);

        operation.setResponseData(responseJson);

        InventoryResponse response =
                inventoryService.addStock(
                        productId,
                        new AddStockRequest(10L),
                        IDEMPOTENCY_KEY
                );

        assertEquals(storedResponse, response);

        verify(
                inventoryRepository,
                never()
        ).findByProductIdForUpdate(any(UUID.class));

        verify(
                inventoryRepository,
                never()
        ).save(any(Inventory.class));

        verify(
                inventoryMovementRepository,
                never()
        ).save(any(InventoryMovement.class));
    }

    @Test
    void addStock_shouldRejectSameKeyWithDifferentRequest() {

        InventoryOperation operation =
                InventoryOperation.builder()
                        .id(UUID.randomUUID())
                        .idempotencyKey(IDEMPOTENCY_KEY)
                        .operationType(
                                InventoryOperationType.ADD_STOCK
                        )
                        .productId(productId)
                        .requestHash("different-hash")
                        .status(
                                InventoryOperationStatus.COMPLETED
                        )
                        .responseData("stored-response")
                        .createdAt(Instant.now())
                        .completedAt(Instant.now())
                        .build();

        when(
                idempotencyHashService.generateHash(any())
        ).thenReturn(REQUEST_HASH);

        when(
                inventoryOperationRepository.tryCreateOperation(
                        any(UUID.class),
                        eq(IDEMPOTENCY_KEY),
                        eq(InventoryOperationType.ADD_STOCK.name()),
                        eq(productId),
                        eq(REQUEST_HASH)
                )
        ).thenReturn(0);

        when(
                inventoryOperationRepository.findByIdempotencyKey(
                        IDEMPOTENCY_KEY
                )
        ).thenReturn(Optional.of(operation));

        assertThrows(
                IdempotencyConflictException.class,
                () -> inventoryService.addStock(
                        productId,
                        new AddStockRequest(20L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(
                inventoryRepository,
                never()
        ).findByProductIdForUpdate(any(UUID.class));

        verify(
                inventoryMovementRepository,
                never()
        ).save(any(InventoryMovement.class));
    }

    @Test
    void addStock_shouldRejectMissingIdempotencyKey() {

        assertThrows(
                MissingIdempotencyKeyException.class,
                () -> inventoryService.addStock(
                        productId,
                        new AddStockRequest(10L),
                        null
                )
        );

        verify(
                inventoryOperationRepository,
                never()
        ).tryCreateOperation(
                any(UUID.class),
                any(String.class),
                any(String.class),
                any(UUID.class),
                any(String.class)
        );
    }

    @Test
    void addStock_shouldRejectBlankIdempotencyKey() {

        assertThrows(
                MissingIdempotencyKeyException.class,
                () -> inventoryService.addStock(
                        productId,
                        new AddStockRequest(10L),
                        " "
                )
        );

        verify(inventoryOperationRepository, never())
                .tryCreateOperation(
                        any(UUID.class),
                        any(String.class),
                        any(String.class),
                        any(UUID.class),
                        any(String.class)
                );
    }

    @Test
    void addStock_shouldRejectIdempotencyKeyLongerThan100Characters() {

        String longKey = "a".repeat(101);

        assertThrows(
                IllegalArgumentException.class,
                () -> inventoryService.addStock(
                        productId,
                        new AddStockRequest(10L),
                        longKey
                )
        );

        verify(
                inventoryOperationRepository,
                never()
        ).tryCreateOperation(
                any(UUID.class),
                any(String.class),
                any(String.class),
                any(UUID.class),
                any(String.class)
        );
    }

    @Test
    void addStock_shouldRejectCurrentlyProcessingOperation() {

        InventoryOperation operation =
                InventoryOperation.builder()
                        .id(UUID.randomUUID())
                        .idempotencyKey(IDEMPOTENCY_KEY)
                        .operationType(
                                InventoryOperationType.ADD_STOCK
                        )
                        .productId(productId)
                        .requestHash(REQUEST_HASH)
                        .status(
                                InventoryOperationStatus.PROCESSING
                        )
                        .createdAt(Instant.now())
                        .build();

        when(
                idempotencyHashService.generateHash(any())
        ).thenReturn(REQUEST_HASH);

        when(
                inventoryOperationRepository.tryCreateOperation(
                        any(UUID.class),
                        eq(IDEMPOTENCY_KEY),
                        eq(InventoryOperationType.ADD_STOCK.name()),
                        eq(productId),
                        eq(REQUEST_HASH)
                )
        ).thenReturn(0);

        when(
                inventoryOperationRepository.findByIdempotencyKey(
                        IDEMPOTENCY_KEY
                )
        ).thenReturn(Optional.of(operation));

        assertThrows(
                IdempotencyConflictException.class,
                () -> inventoryService.addStock(
                        productId,
                        new AddStockRequest(10L),
                        IDEMPOTENCY_KEY
                )
        );

        verify(
                inventoryRepository,
                never()
        ).findByProductIdForUpdate(any(UUID.class));
    }

    @Test
    void reserveStock_shouldUseCorrectOperationType() {

        Inventory inventory = buildInventory(
                100L,
                0L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        inventoryService.reserveStock(
                productId,
                new ReserveStockRequest(10L),
                IDEMPOTENCY_KEY
        );

        verify(
                inventoryOperationRepository
        ).tryCreateOperation(
                any(UUID.class),
                eq(IDEMPOTENCY_KEY),
                eq(InventoryOperationType.RESERVE_STOCK.name()),
                eq(productId),
                eq(REQUEST_HASH)
        );
    }

    @Test
    void releaseStock_shouldUseCorrectOperationType() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        inventoryService.releaseStock(
                productId,
                new ReleaseStockRequest(10L),
                IDEMPOTENCY_KEY
        );

        verify(
                inventoryOperationRepository
        ).tryCreateOperation(
                any(UUID.class),
                eq(IDEMPOTENCY_KEY),
                eq(InventoryOperationType.RELEASE_STOCK.name()),
                eq(productId),
                eq(REQUEST_HASH)
        );
    }

    @Test
    void consumeStock_shouldUseCorrectOperationType() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        inventoryService.consumeStock(
                productId,
                new ConsumeStockRequest(10L),
                IDEMPOTENCY_KEY
        );

        verify(
                inventoryOperationRepository
        ).tryCreateOperation(
                any(UUID.class),
                eq(IDEMPOTENCY_KEY),
                eq(InventoryOperationType.CONSUME_STOCK.name()),
                eq(productId),
                eq(REQUEST_HASH)
        );
    }

    @Test
    void adjustStock_shouldUseCorrectOperationType() {

        Inventory inventory = buildInventory(
                100L,
                20L,
                InventoryStatus.ACTIVE
        );

        prepareSuccessfulIdempotentOperation();

        when(
                inventoryRepository.findByProductIdForUpdate(productId)
        ).thenReturn(Optional.of(inventory));

        when(inventoryRepository.save(inventory))
                .thenReturn(inventory);

        inventoryService.adjustStock(
                productId,
                new AdjustStockRequest(150L),
                IDEMPOTENCY_KEY
        );

        verify(
                inventoryOperationRepository
        ).tryCreateOperation(
                any(UUID.class),
                eq(IDEMPOTENCY_KEY),
                eq(InventoryOperationType.ADJUST_STOCK.name()),
                eq(productId),
                eq(REQUEST_HASH)
        );
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private void prepareSuccessfulIdempotentOperation() {

        prepareIdempotentOperation();

        when(
                inventoryOperationRepository.findById(
                        any(UUID.class)
                )
        ).thenAnswer(invocation ->
                Optional.of(
                        InventoryOperation.builder()
                                .id(invocation.getArgument(0))
                                .idempotencyKey(
                                        IDEMPOTENCY_KEY
                                )
                                .operationType(
                                        InventoryOperationType.ADD_STOCK
                                )
                                .productId(productId)
                                .requestHash(REQUEST_HASH)
                                .status(
                                        InventoryOperationStatus.PROCESSING
                                )
                                .createdAt(Instant.now())
                                .build()
                )
        );

        when(
                inventoryOperationRepository.save(
                        any(InventoryOperation.class)
                )
        ).thenAnswer(invocation ->
                invocation.getArgument(0)
        );
    }

    private void prepareIdempotentOperation() {

        when(
                idempotencyHashService.generateHash(any())
        ).thenReturn(REQUEST_HASH);

        when(
                inventoryOperationRepository.tryCreateOperation(
                        any(UUID.class),
                        eq(IDEMPOTENCY_KEY),
                        any(String.class),
                        eq(productId),
                        eq(REQUEST_HASH)
                )
        ).thenReturn(1);
    }

    private InventoryOperation buildCompletedOperation(
            InventoryOperationType operationType,
            InventoryResponse response) {

        return InventoryOperation.builder()
                .id(UUID.randomUUID())
                .idempotencyKey(IDEMPOTENCY_KEY)
                .operationType(operationType)
                .productId(productId)
                .requestHash(REQUEST_HASH)
                .status(InventoryOperationStatus.COMPLETED)
                .responseData("stored-response")
                .createdAt(Instant.now())
                .completedAt(Instant.now())
                .build();
    }

    private InventoryResponse buildResponse(
            long totalQuantity,
            long reservedQuantity,
            InventoryStatus status) {

        return new InventoryResponse(
                inventoryId,
                productId,
                totalQuantity,
                reservedQuantity,
                totalQuantity - reservedQuantity,
                status,
                0L,
                Instant.now(),
                Instant.now()
        );
    }

    private Inventory buildInventory(
            long totalQuantity,
            long reservedQuantity,
            InventoryStatus status) {

        return Inventory.builder()
                .id(inventoryId)
                .productId(productId)
                .totalQuantity(totalQuantity)
                .reservedQuantity(reservedQuantity)
                .status(status)
                .version(0L)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private InventoryMovement buildMovement(
            long quantity,
            InventoryMovementType movementType) {

        return InventoryMovement.builder()
                .id(UUID.randomUUID())
                .inventoryId(inventoryId)
                .movementType(movementType)
                .quantity(quantity)
                .beforeTotalQuantity(100L)
                .afterTotalQuantity(100L)
                .beforeReservedQuantity(0L)
                .afterReservedQuantity(quantity)
                .createdAt(Instant.now())
                .build();
    }
}