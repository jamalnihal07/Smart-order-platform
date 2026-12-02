package com.smartorderlogistics.logisticsservice.dto.response;

import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ShipmentTrackingEventResponse(

        UUID id,

        UUID shipmentId,

        ShipmentStatus status,

        String description,

        String location,

        OffsetDateTime occurredAt,

        OffsetDateTime createdAt

) {
}