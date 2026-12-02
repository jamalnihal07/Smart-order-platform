package com.smartorderlogistics.logisticsservice.controller;

import com.smartorderlogistics.logisticsservice.dto.request.CreateShipmentRequest;
import com.smartorderlogistics.logisticsservice.dto.request.UpdateShipmentStatusRequest;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentResponse;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentTrackingResponse;
import com.smartorderlogistics.logisticsservice.service.ShipmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shipments")
@RequiredArgsConstructor
public class ShipmentController {

    private final ShipmentService shipmentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('LOGISTICS_OPERATOR', 'ADMIN')")
    public ResponseEntity<ShipmentResponse> createShipment(
            @Valid @RequestBody CreateShipmentRequest request) {

        ShipmentResponse response =
                shipmentService.createShipment(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{shipmentId}")
    @PreAuthorize(
            "hasAnyRole('USER', 'LOGISTICS_OPERATOR', 'ADMIN')"
    )
    public ResponseEntity<ShipmentResponse> getShipmentById(
            @PathVariable UUID shipmentId) {

        ShipmentResponse response =
                shipmentService.getShipmentById(shipmentId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize(
            "hasAnyRole('USER', 'LOGISTICS_OPERATOR', 'ADMIN')"
    )
    public ResponseEntity<ShipmentResponse> getShipmentByOrderId(
            @PathVariable UUID orderId) {

        ShipmentResponse response =
                shipmentService.getShipmentByOrderId(orderId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/tracking/{trackingNumber}")
    @PreAuthorize(
            "hasAnyRole('USER', 'LOGISTICS_OPERATOR', 'ADMIN')"
    )
    public ResponseEntity<ShipmentResponse> getShipmentByTrackingNumber(
            @PathVariable String trackingNumber) {

        ShipmentResponse response =
                shipmentService.getShipmentByTrackingNumber(
                        trackingNumber
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{shipmentId}/tracking")
    @PreAuthorize(
            "hasAnyRole('USER', 'LOGISTICS_OPERATOR', 'ADMIN')"
    )
    public ResponseEntity<ShipmentTrackingResponse> getShipmentTracking(
            @PathVariable UUID shipmentId) {

        ShipmentTrackingResponse response =
                shipmentService.getShipmentTracking(shipmentId);

        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{shipmentId}/status")
    @PreAuthorize("hasAnyRole('LOGISTICS_OPERATOR', 'ADMIN')")
    public ResponseEntity<ShipmentResponse> updateShipmentStatus(
            @PathVariable UUID shipmentId,
            @Valid @RequestBody UpdateShipmentStatusRequest request) {

        ShipmentResponse response =
                shipmentService.updateShipmentStatus(
                        shipmentId,
                        request.status()
                );

        return ResponseEntity.ok(response);
    }
}