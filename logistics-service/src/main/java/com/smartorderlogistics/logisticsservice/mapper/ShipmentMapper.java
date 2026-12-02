package com.smartorderlogistics.logisticsservice.mapper;

import com.smartorderlogistics.logisticsservice.dto.request.CreateShipmentRequest;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentResponse;
import com.smartorderlogistics.logisticsservice.entity.Shipment;
import org.springframework.stereotype.Component;

@Component
public class ShipmentMapper {

    public Shipment toEntity(CreateShipmentRequest request) {
        if (request == null) {
            return null;
        }

        return Shipment.builder()
                .orderId(request.orderId())
                .carrierName(request.carrierName())
                .pickupAddress(request.pickupAddress())
                .deliveryAddress(request.deliveryAddress())
                .build();
    }

    public ShipmentResponse toResponse(Shipment shipment) {
        if (shipment == null) {
            return null;
        }

        return new ShipmentResponse(
                shipment.getId(),
                shipment.getOrderId(),
                shipment.getTrackingNumber(),
                shipment.getStatus(),
                shipment.getCarrierName(),
                shipment.getPickupAddress(),
                shipment.getDeliveryAddress(),
                shipment.getEstimatedDeliveryAt(),
                shipment.getPickedUpAt(),
                shipment.getDeliveredAt(),
                shipment.getCreatedAt(),
                shipment.getUpdatedAt()
        );
    }
}