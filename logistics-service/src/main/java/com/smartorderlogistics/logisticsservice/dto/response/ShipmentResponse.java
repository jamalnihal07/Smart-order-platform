package com.smartorderlogistics.logisticsservice.dto.response;

import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ShipmentResponse(

        UUID id,

        UUID orderId,

        String trackingNumber,

        ShipmentStatus status,

        String carrierName,

        String pickupAddress,

        String deliveryAddress,

        OffsetDateTime estimatedDeliveryAt,

        OffsetDateTime pickedUpAt,

        OffsetDateTime deliveredAt,

        OffsetDateTime createdAt,

        OffsetDateTime updatedAt

) {
}