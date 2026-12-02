package com.smartorderlogistics.logisticsservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateShipmentRequest(

        @NotNull(message = "Order ID is required")
        UUID orderId,

        @NotBlank(message = "Pickup address is required")
        String pickupAddress,

        @NotBlank(message = "Delivery address is required")
        String deliveryAddress,

        String carrierName

) {
}