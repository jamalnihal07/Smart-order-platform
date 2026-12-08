package com.smartorderlogistics.inventoryservice;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.smartorderlogistics.inventoryservice.dto.request.CreateInventoryRequest;
import com.smartorderlogistics.inventoryservice.dto.request.ReserveStockRequest;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementPageResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;
import com.smartorderlogistics.inventoryservice.entity.Inventory;
import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import com.smartorderlogistics.inventoryservice.repository.InventoryMovementRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryOperationRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryRepository;
import com.smartorderlogistics.inventoryservice.service.InventoryService;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("test")
class InventoryIdempotencyConcurrencyIntegrationTest {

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

    @Autowired
    private InventoryOperationRepository inventoryOperationRepository;

    @Test
    void concurrentRequestsWithSameIdempotencyKey_shouldExecuteMutationOnlyOnce()
            throws Exception {

        UUID productId = UUID.randomUUID();

        String idempotencyKey =
                "same-concurrent-reservation-key";

        inventoryService.createInventory(
                new CreateInventoryRequest(
                        productId,
                        10L
                )
        );

        ExecutorService executorService =
                Executors.newFixedThreadPool(2);

        try {

            Callable<InventoryResponse> reservationOne =
                    () -> inventoryService.reserveStock(
                            productId,
                            new ReserveStockRequest(4L),
                            idempotencyKey
                    );

            Callable<InventoryResponse> reservationTwo =
                    () -> inventoryService.reserveStock(
                            productId,
                            new ReserveStockRequest(4L),
                            idempotencyKey
                    );

            List<Future<InventoryResponse>> futures =
                    executorService.invokeAll(
                            List.of(
                                    reservationOne,
                                    reservationTwo
                            )
                    );

            InventoryResponse responseOne =
                    futures.get(0).get();

            InventoryResponse responseTwo =
                    futures.get(1).get();

            assertNotNull(responseOne);
            assertNotNull(responseTwo);

            assertEquals(
                    responseOne.id(),
                    responseTwo.id()
            );

            assertEquals(
                    productId,
                    responseOne.productId()
            );

            assertEquals(
                    10L,
                    responseOne.totalQuantity()
            );

            assertEquals(
                    4L,
                    responseOne.reservedQuantity()
            );

            assertEquals(
                    6L,
                    responseOne.availableQuantity()
            );

            assertEquals(
                    responseOne.totalQuantity(),
                    responseTwo.totalQuantity()
            );

            assertEquals(
                    responseOne.reservedQuantity(),
                    responseTwo.reservedQuantity()
            );

            assertEquals(
                    responseOne.availableQuantity(),
                    responseTwo.availableQuantity()
            );

            Inventory inventory =
                    inventoryRepository
                            .findByProductId(productId)
                            .orElseThrow();

            assertEquals(
                    10L,
                    inventory.getTotalQuantity()
            );

            assertEquals(
                    4L,
                    inventory.getReservedQuantity()
            );

            assertEquals(
                    6L,
                    inventory.getAvailableQuantity()
            );

            assertEquals(
                    InventoryStatus.ACTIVE,
                    inventory.getStatus()
            );

            InventoryMovementPageResponse movementHistory =
                    inventoryService.getMovementHistory(
                            productId,
                            0,
                            20
                    );

            assertEquals(
                    1,
                    movementHistory.totalElements()
            );

            assertEquals(
                    1,
                    movementHistory.content().size()
            );

            assertEquals(
                    4L,
                    movementHistory.content()
                            .get(0)
                            .quantity()
            );

            assertEquals(
                    "STOCK_RESERVED",
                    movementHistory.content()
                            .get(0)
                            .movementType()
                            .name()
            );

            assertEquals(
                    1L,
                    inventoryOperationRepository.count()
            );

        } finally {

            executorService.shutdown();

            if (!executorService.awaitTermination(
                    10,
                    TimeUnit.SECONDS
            )) {
                executorService.shutdownNow();
            }
        }
    }
}