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
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementPageResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;
import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import com.smartorderlogistics.inventoryservice.repository.InventoryMovementRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryRepository;
import com.smartorderlogistics.inventoryservice.service.InventoryService;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("test")
class InventoryMutationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryMovementRepository inventoryMovementRepository;

    @Test
    void completeInventoryLifecycle_shouldMaintainConsistentStateAndAuditTrail() {

        UUID productId = UUID.randomUUID();

        /*
         * ---------------------------------------------------------
         * 1. CREATE INVENTORY
         * ---------------------------------------------------------
         */

        InventoryResponse created =
                inventoryService.createInventory(
                        new CreateInventoryRequest(
                                productId,
                                100L
                        )
                );

        assertNotNull(created);

        assertEquals(
                productId,
                created.productId()
        );

        assertEquals(
                100L,
                created.totalQuantity()
        );

        assertEquals(
                0L,
                created.reservedQuantity()
        );

        assertEquals(
                100L,
                created.availableQuantity()
        );

        assertEquals(
                InventoryStatus.ACTIVE,
                created.status()
        );

        /*
         * Inventory creation should NOT create
         * an inventory movement.
         */

        assertEquals(
                0,
                inventoryMovementRepository.count()
        );

        /*
         * ---------------------------------------------------------
         * 2. ADD STOCK
         * ---------------------------------------------------------
         */

        InventoryResponse afterAdd =
                inventoryService.addStock(
                        productId,
                        new AddStockRequest(50L),
                        "integration-add-stock-1"
                );

        assertEquals(
                150L,
                afterAdd.totalQuantity()
        );

        assertEquals(
                0L,
                afterAdd.reservedQuantity()
        );

        assertEquals(
                150L,
                afterAdd.availableQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 3. VERIFY ADD MOVEMENT
         * ---------------------------------------------------------
         */

        InventoryMovementPageResponse afterAddHistory =
                inventoryService.getMovementHistory(
                        productId,
                        0,
                        20
                );

        assertEquals(
                1,
                afterAddHistory.totalElements()
        );

        InventoryMovementResponse addMovement =
                afterAddHistory.content().get(0);

        assertEquals(
                "STOCK_ADDED",
                addMovement.movementType().name()
        );

        assertEquals(
                50L,
                addMovement.quantity()
        );

        assertEquals(
                100L,
                addMovement.beforeTotalQuantity()
        );

        assertEquals(
                150L,
                addMovement.afterTotalQuantity()
        );

        assertEquals(
                0L,
                addMovement.beforeReservedQuantity()
        );

        assertEquals(
                0L,
                addMovement.afterReservedQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 4. RESERVE STOCK
         * ---------------------------------------------------------
         */

        InventoryResponse afterReserve =
                inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(80L),
                        "integration-reserve-stock-1"
                );

        assertEquals(
                150L,
                afterReserve.totalQuantity()
        );

        assertEquals(
                80L,
                afterReserve.reservedQuantity()
        );

        assertEquals(
                70L,
                afterReserve.availableQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 5. VERIFY RESERVATION MOVEMENT
         * ---------------------------------------------------------
         */

        InventoryMovementPageResponse afterReserveHistory =
                inventoryService.getMovementHistory(
                        productId,
                        0,
                        20
                );

        assertEquals(
                2,
                afterReserveHistory.totalElements()
        );

        InventoryMovementResponse reserveMovement =
                findMovement(
                        afterReserveHistory.content(),
                        "STOCK_RESERVED"
                );

        assertEquals(
                80L,
                reserveMovement.quantity()
        );

        assertEquals(
                150L,
                reserveMovement.beforeTotalQuantity()
        );

        assertEquals(
                150L,
                reserveMovement.afterTotalQuantity()
        );

        assertEquals(
                0L,
                reserveMovement.beforeReservedQuantity()
        );

        assertEquals(
                80L,
                reserveMovement.afterReservedQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 6. RELEASE PART OF RESERVATION
         * ---------------------------------------------------------
         */

        InventoryResponse afterRelease =
                inventoryService.releaseStock(
                        productId,
                        new ReleaseStockRequest(30L),
                        "integration-release-stock-1"
                );

        assertEquals(
                150L,
                afterRelease.totalQuantity()
        );

        assertEquals(
                50L,
                afterRelease.reservedQuantity()
        );

        assertEquals(
                100L,
                afterRelease.availableQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 7. VERIFY RELEASE MOVEMENT
         * ---------------------------------------------------------
         */

        InventoryMovementPageResponse afterReleaseHistory =
                inventoryService.getMovementHistory(
                        productId,
                        0,
                        20
                );

        assertEquals(
                3,
                afterReleaseHistory.totalElements()
        );

        InventoryMovementResponse releaseMovement =
                findMovement(
                        afterReleaseHistory.content(),
                        "STOCK_RELEASED"
                );

        assertEquals(
                30L,
                releaseMovement.quantity()
        );

        assertEquals(
                150L,
                releaseMovement.beforeTotalQuantity()
        );

        assertEquals(
                150L,
                releaseMovement.afterTotalQuantity()
        );

        assertEquals(
                80L,
                releaseMovement.beforeReservedQuantity()
        );

        assertEquals(
                50L,
                releaseMovement.afterReservedQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 8. RESERVE AGAIN
         * ---------------------------------------------------------
         */

        InventoryResponse afterSecondReserve =
                inventoryService.reserveStock(
                        productId,
                        new ReserveStockRequest(40L),
                        "integration-reserve-stock-2"
                );

        assertEquals(
                150L,
                afterSecondReserve.totalQuantity()
        );

        assertEquals(
                90L,
                afterSecondReserve.reservedQuantity()
        );

        assertEquals(
                60L,
                afterSecondReserve.availableQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 9. CONSUME RESERVED STOCK
         * ---------------------------------------------------------
         */

        InventoryResponse afterConsume =
                inventoryService.consumeStock(
                        productId,
                        new ConsumeStockRequest(60L),
                        "integration-consume-stock-1"
                );

        assertEquals(
                90L,
                afterConsume.totalQuantity()
        );

        assertEquals(
                30L,
                afterConsume.reservedQuantity()
        );

        assertEquals(
                60L,
                afterConsume.availableQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 10. VERIFY CONSUMPTION MOVEMENT
         * ---------------------------------------------------------
         */

        InventoryMovementPageResponse afterConsumeHistory =
                inventoryService.getMovementHistory(
                        productId,
                        0,
                        20
                );

        assertEquals(
                5,
                afterConsumeHistory.totalElements()
        );

        InventoryMovementResponse consumeMovement =
                findMovement(
                        afterConsumeHistory.content(),
                        "STOCK_CONSUMED"
                );

        assertEquals(
                60L,
                consumeMovement.quantity()
        );

        assertEquals(
                150L,
                consumeMovement.beforeTotalQuantity()
        );

        assertEquals(
                90L,
                consumeMovement.afterTotalQuantity()
        );

        assertEquals(
                90L,
                consumeMovement.beforeReservedQuantity()
        );

        assertEquals(
                30L,
                consumeMovement.afterReservedQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 11. ADJUST STOCK
         * ---------------------------------------------------------
         */

        InventoryResponse afterAdjustment =
                inventoryService.adjustStock(
                        productId,
                        new AdjustStockRequest(120L),
                        "integration-adjust-stock-1"
                );

        assertEquals(
                120L,
                afterAdjustment.totalQuantity()
        );

        assertEquals(
                30L,
                afterAdjustment.reservedQuantity()
        );

        assertEquals(
                90L,
                afterAdjustment.availableQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 12. VERIFY ADJUSTMENT MOVEMENT
         * ---------------------------------------------------------
         */

        InventoryMovementPageResponse finalHistory =
                inventoryService.getMovementHistory(
                        productId,
                        0,
                        20
                );

        assertEquals(
                6,
                finalHistory.totalElements()
        );

        InventoryMovementResponse adjustmentMovement =
                findMovement(
                        finalHistory.content(),
                        "STOCK_ADJUSTED"
                );

        assertEquals(
                30L,
                adjustmentMovement.quantity()
        );

        assertEquals(
                90L,
                adjustmentMovement.beforeTotalQuantity()
        );

        assertEquals(
                120L,
                adjustmentMovement.afterTotalQuantity()
        );

        assertEquals(
                30L,
                adjustmentMovement.beforeReservedQuantity()
        );

        assertEquals(
                30L,
                adjustmentMovement.afterReservedQuantity()
        );

        /*
         * ---------------------------------------------------------
         * 13. VERIFY FINAL DATABASE STATE
         * ---------------------------------------------------------
         */

        var finalInventory =
                inventoryRepository
                        .findByProductId(productId)
                        .orElseThrow();

        assertEquals(
                120L,
                finalInventory.getTotalQuantity()
        );

        assertEquals(
                30L,
                finalInventory.getReservedQuantity()
        );

        assertEquals(
                90L,
                finalInventory.getAvailableQuantity()
        );

        assertEquals(
                InventoryStatus.ACTIVE,
                finalInventory.getStatus()
        );

        /*
         * ---------------------------------------------------------
         * 14. FINAL MOVEMENT COUNT
         * ---------------------------------------------------------
         */

        assertEquals(
                6,
                inventoryMovementRepository.count()
        );
    }

    private InventoryMovementResponse findMovement(
            List<InventoryMovementResponse> movements,
            String movementType) {

        return movements.stream()
                .filter(movement ->
                        movement.movementType()
                                .name()
                                .equals(movementType))
                .findFirst()
                .orElseThrow();
    }
}