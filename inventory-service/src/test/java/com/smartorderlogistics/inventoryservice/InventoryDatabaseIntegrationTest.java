package com.smartorderlogistics.inventoryservice;


import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.smartorderlogistics.inventoryservice.entity.Inventory;
import com.smartorderlogistics.inventoryservice.entity.InventoryOperation;
import com.smartorderlogistics.inventoryservice.entity.InventoryOperationStatus;
import com.smartorderlogistics.inventoryservice.entity.InventoryOperationType;
import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import com.smartorderlogistics.inventoryservice.repository.InventoryOperationRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryRepository;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("test")
class InventoryDatabaseIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryOperationRepository inventoryOperationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void springContext_shouldStartWithRepositoriesAvailable() {

        assertNotNull(inventoryRepository);
        assertNotNull(inventoryOperationRepository);
        assertNotNull(jdbcTemplate);
    }

    @Test
    void flyway_shouldCreateAllInventoryTables() {

        Integer inventoriesCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'inventories'
                """,
                Integer.class
        );

        Integer movementsCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'inventory_movements'
                """,
                Integer.class
        );

        Integer operationsCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'inventory_operations'
                """,
                Integer.class
        );

        assertEquals(1, inventoriesCount);
        assertEquals(1, movementsCount);
        assertEquals(1, operationsCount);
    }

    @Test
    void inventoryRepository_shouldPersistAndReadInventory() {

        UUID productId = UUID.randomUUID();

        Inventory inventory = Inventory.builder()
                .productId(productId)
                .totalQuantity(100L)
                .reservedQuantity(20L)
                .status(InventoryStatus.ACTIVE)
                .build();

        Inventory savedInventory =
                inventoryRepository.saveAndFlush(inventory);

        assertNotNull(savedInventory.getId());

        Optional<Inventory> result =
                inventoryRepository.findById(savedInventory.getId());

        assertTrue(result.isPresent());

        Inventory persistedInventory = result.get();

        assertEquals(
                productId,
                persistedInventory.getProductId()
        );

        assertEquals(
                100L,
                persistedInventory.getTotalQuantity()
        );

        assertEquals(
                20L,
                persistedInventory.getReservedQuantity()
        );

        assertEquals(
                InventoryStatus.ACTIVE,
                persistedInventory.getStatus()
        );
    }

    @Test
    void inventoryDatabase_shouldRejectDuplicateProductId() {

        UUID productId = UUID.randomUUID();

        Inventory firstInventory = Inventory.builder()
                .productId(productId)
                .totalQuantity(100L)
                .reservedQuantity(0L)
                .status(InventoryStatus.ACTIVE)
                .build();

        inventoryRepository.saveAndFlush(firstInventory);

        Inventory duplicateInventory = Inventory.builder()
                .productId(productId)
                .totalQuantity(50L)
                .reservedQuantity(0L)
                .status(InventoryStatus.ACTIVE)
                .build();

        assertThrows(
                Exception.class,
                () -> inventoryRepository.saveAndFlush(
                        duplicateInventory
                )
        );
    }

    @Test
    void inventoryDatabase_shouldRejectNegativeTotalQuantity() {

        UUID inventoryId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        assertThrows(
                Exception.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO inventories (
                            id,
                            product_id,
                            total_quantity,
                            reserved_quantity,
                            status,
                            version
                        )
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                        inventoryId,
                        productId,
                        -1L,
                        0L,
                        "ACTIVE",
                        0L
                )
        );
    }

    @Test
    void inventoryDatabase_shouldRejectReservedQuantityGreaterThanTotal() {

        UUID inventoryId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        assertThrows(
                Exception.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO inventories (
                            id,
                            product_id,
                            total_quantity,
                            reserved_quantity,
                            status,
                            version
                        )
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                        inventoryId,
                        productId,
                        10L,
                        11L,
                        "ACTIVE",
                        0L
                )
        );
    }

    @Test
    void inventoryDatabase_shouldRejectInvalidInventoryStatus() {

        UUID inventoryId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        assertThrows(
                Exception.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO inventories (
                            id,
                            product_id,
                            total_quantity,
                            reserved_quantity,
                            status,
                            version
                        )
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                        inventoryId,
                        productId,
                        10L,
                        0L,
                        "INVALID_STATUS",
                        0L
                )
        );
    }

    @Test
    void inventoryOperationRepository_shouldPersistIdempotencyOperation() {

        UUID productId = UUID.randomUUID();

        InventoryOperation operation = InventoryOperation.builder()
                .idempotencyKey(
                        "integration-test-key-" + UUID.randomUUID()
                )
                .operationType(
                        InventoryOperationType.ADD_STOCK
                )
                .productId(productId)
                .requestHash(
                        "integration-test-request-hash"
                )
                .status(
                        InventoryOperationStatus.PROCESSING
                )
                .build();

        InventoryOperation savedOperation =
                inventoryOperationRepository.saveAndFlush(operation);

        assertNotNull(savedOperation.getId());

        Optional<InventoryOperation> result =
                inventoryOperationRepository.findById(
                        savedOperation.getId()
                );

        assertTrue(result.isPresent());

        InventoryOperation persistedOperation = result.get();

        assertEquals(
                operation.getIdempotencyKey(),
                persistedOperation.getIdempotencyKey()
        );

        assertEquals(
                InventoryOperationType.ADD_STOCK,
                persistedOperation.getOperationType()
        );

        assertEquals(
                productId,
                persistedOperation.getProductId()
        );

        assertEquals(
                InventoryOperationStatus.PROCESSING,
                persistedOperation.getStatus()
        );
    }

    @Test
    void inventoryOperationDatabase_shouldRejectDuplicateIdempotencyKey() {

        String idempotencyKey =
                "duplicate-key-" + UUID.randomUUID();

        InventoryOperation firstOperation =
                InventoryOperation.builder()
                        .idempotencyKey(idempotencyKey)
                        .operationType(
                                InventoryOperationType.ADD_STOCK
                        )
                        .productId(UUID.randomUUID())
                        .requestHash("hash-1")
                        .status(
                                InventoryOperationStatus.PROCESSING
                        )
                        .build();

        inventoryOperationRepository.saveAndFlush(firstOperation);

        InventoryOperation duplicateOperation =
                InventoryOperation.builder()
                        .idempotencyKey(idempotencyKey)
                        .operationType(
                                InventoryOperationType.ADD_STOCK
                        )
                        .productId(UUID.randomUUID())
                        .requestHash("hash-2")
                        .status(
                                InventoryOperationStatus.PROCESSING
                        )
                        .build();

        assertThrows(
                Exception.class,
                () -> inventoryOperationRepository.saveAndFlush(
                        duplicateOperation
                )
        );
    }

    @Test
    void inventoryDatabase_shouldUseTimestampWithTimeZone() {

        String dataType = jdbcTemplate.queryForObject(
                """
                SELECT data_type
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'inventories'
                  AND column_name = 'created_at'
                """,
                String.class
        );

        String datetimePrecision = jdbcTemplate.queryForObject(
                """
                SELECT datetime_precision
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'inventories'
                  AND column_name = 'created_at'
                """,
                String.class
        );

        assertEquals(
                "timestamp with time zone",
                dataType
        );

        assertNotNull(datetimePrecision);
    }
}