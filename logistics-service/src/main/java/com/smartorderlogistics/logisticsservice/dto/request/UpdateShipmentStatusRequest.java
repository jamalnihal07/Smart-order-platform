package com.smartorderlogistics.logisticsservice.dto.request;

import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateShipmentStatusRequest(

        @NotNull(message = "Shipment status is required")
        ShipmentStatus status

) {
}