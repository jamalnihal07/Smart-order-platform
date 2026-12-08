package com.smartorderlogistics.inventoryservice;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.smartorderlogistics.inventoryservice.dto.request.AddStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.AdjustStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ConsumeStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.CreateInventoryRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReleaseStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReserveStockRequest;
import com.smartorderlogistics.inventoryservice.dto.request.UpdateInventoryStatusRequest;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;
import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import com.smartorderlogistics.inventoryservice.exception.InsufficientReservedStockException;
import com.smartorderlogistics.inventoryservice.exception.InsufficientReservedStockForConsumptionException;
import com.smartorderlogistics.inventoryservice.exception.InsufficientStockException;
import com.smartorderlogistics.inventoryservice.exception.InvalidStockAdjustmentException;
import com.smartorderlogistics.inventoryservice.repository.InventoryRepository;
import com.smartorderlogistics.inventoryservice.service.InventoryService;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("test")
class InventoryEdgeCaseIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Test
    void reserveExactAvailableQuantity_shouldSucceed() {

        UUID productId = createInventory(100L);

        InventoryResponse reserved =
                inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(100L),
                        "edge-reserve-exact-available"
                );

        assertEquals(
                100L,
                reserved.totalQuantity()
        );

        assertEquals(
                100L,
                reserved.reservedQuantity()
        );

        assertEquals(
                0L,
                reserved.availableQuantity()
        );
    }

    @Test
    void reserveMoreThanAvailable_shouldFail() {

        UUID productId = createInventory(100L);

        reserve(
                productId,
                60L,
                "edge-reserve-initial"
        );

        assertThrows(
                InsufficientStockException.class,
                () -> inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(41L),
                        "edge-reserve-too-much"
                )
        );

        InventoryResponse inventory =
                inventoryService.getInventoryByProductId(productId);

        assertEquals(
                100L,
                inventory.totalQuantity()
        );

        assertEquals(
                60L,
                inventory.reservedQuantity()
        );

        assertEquals(
                40L,
                inventory.availableQuantity()
        );
    }

    @Test
    void releaseExactReservedQuantity_shouldSucceed() {

        UUID productId = createInventory(100L);

        reserve(
                productId,
                60L,
                "edge-release-initial"
        );

        InventoryResponse released =
                inventoryService.releaseStock(
                        productId,
                        new ReleaseStockRequest(60L),
                        "edge-release-exact"
                );

        assertEquals(
                100L,
                released.totalQuantity()
        );

        assertEquals(
                0L,
                released.reservedQuantity()
        );

        assertEquals(
                100L,
                released.availableQuantity()
        );
    }

    @Test
    void releaseMoreThanReserved_shouldFail() {

        UUID productId = createInventory(100L);

        reserve(
                productId,
                30L,
                "edge-release-initial"
        );

        assertThrows(
                InsufficientReservedStockException.class,
                () -> inventoryService.releaseStock(
                        productId,
                        new ReleaseStockRequest(31L),
                        "edge-release-too-much"
                )
        );

        InventoryResponse inventory =
                inventoryService.getInventoryByProductId(productId);

        assertEquals(
                30L,
                inventory.reservedQuantity()
        );

        assertEquals(
                70L,
                inventory.availableQuantity()
        );
    }

    @Test
    void consumeExactReservedQuantity_shouldSucceed() {

        UUID productId = createInventory(100L);

        reserve(
                productId,
                60L,
                "edge-consume-initial"
        );

        InventoryResponse consumed =
                inventoryService.consumeStock(
                        productId,
                        new ConsumeStockRequest(60L),
                        "edge-consume-exact"
                );

        assertEquals(
                40L,
                consumed.totalQuantity()
        );

        assertEquals(
                0L,
                consumed.reservedQuantity()
        );

        assertEquals(
                40L,
                consumed.availableQuantity()
        );
    }

    @Test
    void consumeMoreThanReserved_shouldFail() {

        UUID productId = createInventory(100L);

        reserve(
                productId,
                30L,
                "edge-consume-initial"
        );

        assertThrows(
                InsufficientReservedStockForConsumptionException.class,
                () -> inventoryService.consumeStock(
                        productId,
                        new ConsumeStockRequest(31L),
                        "edge-consume-too-much"
                )
        );

        InventoryResponse inventory =
                inventoryService.getInventoryByProductId(productId);

        assertEquals(
                100L,
                inventory.totalQuantity()
        );

        assertEquals(
                30L,
                inventory.reservedQuantity()
        );

        assertEquals(
                70L,
                inventory.availableQuantity()
        );
    }

    @Test
    void adjustStockToExactlyReservedQuantity_shouldSucceed() {

        UUID productId = createInventory(100L);

        reserve(
                productId,
                40L,
                "edge-adjust-initial"
        );

        InventoryResponse adjusted =
                inventoryService.adjustStock(
                        productId,
                        new AdjustStockRequest(40L),
                        "edge-adjust-exact-reserved"
                );

        assertEquals(
                40L,
                adjusted.totalQuantity()
        );

        assertEquals(
                40L,
                adjusted.reservedQuantity()
        );

        assertEquals(
                0L,
                adjusted.availableQuantity()
        );
    }

    @Test
    void adjustStockBelowReservedQuantity_shouldFail() {

        UUID productId = createInventory(100L);

        reserve(
                productId,
                40L,
                "edge-adjust-invalid-initial"
        );

        assertThrows(
                InvalidStockAdjustmentException.class,
                () -> inventoryService.adjustStock(
                        productId,
                        new AdjustStockRequest(39L),
                        "edge-adjust-below-reserved"
                )
        );

        InventoryResponse inventory =
                inventoryService.getInventoryByProductId(productId);

        assertEquals(
                100L,
                inventory.totalQuantity()
        );

        assertEquals(
                40L,
                inventory.reservedQuantity()
        );

        assertEquals(
                60L,
                inventory.availableQuantity()
        );
    }

    @Test
    void inactiveInventory_shouldRejectStockMutation() {

        UUID productId = createInventory(100L);

        inventoryService.updateStatus(
                productId,
                new UpdateInventoryStatusRequest(
                        InventoryStatus.INACTIVE
                )
        );

        assertThrows(
                RuntimeException.class,
                () -> inventoryService.addStock(
                        productId,
                        new AddStockRequest(10L),
                        "edge-inactive-add"
                )
        );

        assertThrows(
                RuntimeException.class,
                () -> inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(10L),
                        "edge-inactive-reserve"
                )
        );

        InventoryResponse inventory =
                inventoryService.getInventoryByProductId(productId);

        assertEquals(
                InventoryStatus.INACTIVE,
                inventory.status()
        );

        assertEquals(
                100L,
                inventory.totalQuantity()
        );

        assertEquals(
                0L,
                inventory.reservedQuantity()
        );
    }

    @Test
    void idempotentRetry_shouldReturnSameBusinessResult() {

        UUID productId = createInventory(100L);

        String idempotencyKey =
                "edge-idempotent-retry";

        InventoryResponse first =
                inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(25L),
                        idempotencyKey
                );

        InventoryResponse retry =
                inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(25L),
                        idempotencyKey
                );

        assertEquals(
                first.id(),
                retry.id()
        );

        assertEquals(
                first.totalQuantity(),
                retry.totalQuantity()
        );

        assertEquals(
                first.reservedQuantity(),
                retry.reservedQuantity()
        );

        assertEquals(
                first.availableQuantity(),
                retry.availableQuantity()
        );

        InventoryResponse finalInventory =
                inventoryService.getInventoryByProductId(productId);

        assertEquals(
                25L,
                finalInventory.reservedQuantity()
        );

        assertEquals(
                75L,
                finalInventory.availableQuantity()
        );
    }

    private UUID createInventory(long quantity) {

        UUID productId = UUID.randomUUID();

        inventoryService.createInventory(
                new CreateInventoryRequest(
                        productId,
                        quantity
                )
        );

        return productId;
    }

    private void reserve(
            UUID productId,
            long quantity,
            String idempotencyKey) {

        inventoryService.reserveStock(
                productId,
                new ReserveStockRequest(quantity),
                idempotencyKey + "-" + UUID.randomUUID()
        );
    }
}