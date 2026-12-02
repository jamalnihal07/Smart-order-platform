package com.smartorderlogistics.logisticsservice.dto.response;

import java.util.List;
import java.util.UUID;

public record ShipmentTrackingResponse(

        UUID shipmentId,

        String trackingNumber,

        List<ShipmentTrackingEventResponse> events

) {
}