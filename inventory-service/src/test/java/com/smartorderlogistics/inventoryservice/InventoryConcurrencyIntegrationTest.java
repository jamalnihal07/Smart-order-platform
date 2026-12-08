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
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;
import com.smartorderlogistics.inventoryservice.entity.Inventory;
import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import com.smartorderlogistics.inventoryservice.exception.InsufficientStockException;
import com.smartorderlogistics.inventoryservice.repository.InventoryMovementRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryOperationRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryRepository;
import com.smartorderlogistics.inventoryservice.service.InventoryService;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("test")
class InventoryConcurrencyIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Test
    void concurrentReservations_shouldNotOversellInventory()
            throws Exception {

        UUID productId = UUID.randomUUID();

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
                            new ReserveStockRequest(7L),
                            "concurrent-reservation-key-1"
                    );

            Callable<InventoryResponse> reservationTwo =
                    () -> inventoryService.reserveStock(
                            productId,
                            new ReserveStockRequest(7L),
                            "concurrent-reservation-key-2"
                    );

            List<Future<InventoryResponse>> futures =
                    executorService.invokeAll(
                            List.of(
                                    reservationOne,
                                    reservationTwo
                            )
                    );

            int successfulReservations = 0;
            int insufficientStockFailures = 0;

            for (Future<InventoryResponse> future : futures) {

                try {
                    InventoryResponse response =
                            future.get();

                    assertNotNull(response);

                    successfulReservations++;

                } catch (ExecutionException exception) {

                    Throwable cause =
                            exception.getCause();

                    if (cause instanceof InsufficientStockException) {
                        insufficientStockFailures++;
                    } else {
                        throw exception;
                    }
                }
            }

            assertEquals(
                    1,
                    successfulReservations,
                    "Exactly one concurrent reservation should succeed"
            );

            assertEquals(
                    1,
                    insufficientStockFailures,
                    "Exactly one concurrent reservation should fail"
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
                    7L,
                    inventory.getReservedQuantity()
            );

            assertEquals(
                    3L,
                    inventory.getAvailableQuantity()
            );

            assertEquals(
                    InventoryStatus.ACTIVE,
                    inventory.getStatus()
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