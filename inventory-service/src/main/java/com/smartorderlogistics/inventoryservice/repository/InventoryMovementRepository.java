package com.smartorderlogistics.inventoryservice.repository;

import com.smartorderlogistics.inventoryservice.entity.InventoryMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface InventoryMovementRepository
        extends JpaRepository<InventoryMovement, UUID> {

    Page<InventoryMovement> findAllByInventoryIdOrderByCreatedAtDesc(
            UUID inventoryId,
            Pageable pageable
    );
}