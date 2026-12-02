package com.smartorderlogistics.inventoryservice.repository;

import com.smartorderlogistics.inventoryservice.entity.InventoryOperation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface InventoryOperationRepository
        extends JpaRepository<InventoryOperation, UUID> {

    Optional<InventoryOperation> findByIdempotencyKey(
            String idempotencyKey
    );

    @Modifying
    @Query(
            value = """
                    INSERT INTO inventory_operations (
                        id,
                        idempotency_key,
                        operation_type,
                        product_id,
                        request_hash,
                        status,
                        created_at
                    )
                    VALUES (
                        :id,
                        :idempotencyKey,
                        :operationType,
                        :productId,
                        :requestHash,
                        'PROCESSING',
                        CURRENT_TIMESTAMP
                    )
                    ON CONFLICT (idempotency_key)
                    DO NOTHING
                    """,
            nativeQuery = true
    )
    int tryCreateOperation(
            @Param("id") UUID id,
            @Param("idempotencyKey") String idempotencyKey,
            @Param("operationType") String operationType,
            @Param("productId") UUID productId,
            @Param("requestHash") String requestHash
    );
}