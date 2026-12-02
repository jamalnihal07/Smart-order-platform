package com.smartorderlogistics.logisticsservice.repository;

import com.smartorderlogistics.logisticsservice.entity.Shipment;
import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID> {

    Optional<Shipment> findByOrderId(UUID orderId);

    Optional<Shipment> findByTrackingNumber(String trackingNumber);

    boolean existsByOrderId(UUID orderId);

    boolean existsByTrackingNumber(String trackingNumber);

    List<Shipment> findAllByStatus(ShipmentStatus status);
}