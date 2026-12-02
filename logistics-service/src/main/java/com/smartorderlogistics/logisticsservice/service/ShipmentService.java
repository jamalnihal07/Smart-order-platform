package com.smartorderlogistics.logisticsservice.service;

import com.smartorderlogistics.logisticsservice.dto.request.CreateShipmentRequest;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentResponse;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentTrackingResponse;
import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;

import java.util.UUID;

public interface ShipmentService {

    ShipmentResponse createShipment(CreateShipmentRequest request);

    ShipmentResponse getShipmentById(UUID shipmentId);

    ShipmentResponse getShipmentByOrderId(UUID orderId);

    ShipmentResponse getShipmentByTrackingNumber(String trackingNumber);

    ShipmentResponse updateShipmentStatus(
            UUID shipmentId,
            ShipmentStatus newStatus
    );

    ShipmentTrackingResponse getShipmentTracking(
            UUID shipmentId
    );
}