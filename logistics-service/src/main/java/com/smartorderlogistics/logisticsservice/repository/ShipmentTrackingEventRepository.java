package com.smartorderlogistics.logisticsservice.repository;

import com.smartorderlogistics.logisticsservice.entity.ShipmentTrackingEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ShipmentTrackingEventRepository
        extends JpaRepository<ShipmentTrackingEvent, UUID> {

    List<ShipmentTrackingEvent> findAllByShipmentIdOrderByOccurredAtAsc(
            UUID shipmentId
    );
}