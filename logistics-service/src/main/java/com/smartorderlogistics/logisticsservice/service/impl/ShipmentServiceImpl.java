package com.smartorderlogistics.logisticsservice.service.impl;

import com.smartorderlogistics.logisticsservice.dto.request.CreateShipmentRequest;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentResponse;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentTrackingEventResponse;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentTrackingResponse;
import com.smartorderlogistics.logisticsservice.entity.Shipment;
import com.smartorderlogistics.logisticsservice.entity.ShipmentTrackingEvent;
import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;
import com.smartorderlogistics.logisticsservice.exception.BusinessException;
import com.smartorderlogistics.logisticsservice.exception.ResourceNotFoundException;
import com.smartorderlogistics.logisticsservice.mapper.ShipmentMapper;
import com.smartorderlogistics.logisticsservice.repository.ShipmentRepository;
import com.smartorderlogistics.logisticsservice.repository.ShipmentTrackingEventRepository;
import com.smartorderlogistics.logisticsservice.service.ShipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShipmentServiceImpl implements ShipmentService {

    private final ShipmentRepository shipmentRepository;
    private final ShipmentTrackingEventRepository trackingEventRepository;
    private final ShipmentMapper shipmentMapper;

    @Override
    @Transactional
    public ShipmentResponse createShipment(CreateShipmentRequest request) {

        validateCreateRequest(request);

        if (shipmentRepository.existsByOrderId(request.orderId())) {
            throw new BusinessException(
                    "Shipment already exists for order: "
                            + request.orderId()
            );
        }

        Shipment shipment = shipmentMapper.toEntity(request);

        /*
         * ID, version, createdAt and updatedAt are intentionally NOT
         * assigned here.
         *
         * Shipment implements Persistable<UUID>, so Spring Data knows
         * this is a new entity and will use EntityManager.persist().
         *
         * The Shipment entity's @PrePersist callback generates the ID
         * and timestamps.
         *
         * Hibernate manages the @Version field.
         */
        shipment.setTrackingNumber(generateTrackingNumber());
        shipment.setStatus(ShipmentStatus.CREATED);

        Shipment savedShipment = shipmentRepository.save(shipment);

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        createTrackingEvent(
                savedShipment,
                ShipmentStatus.CREATED,
                "Shipment created",
                null,
                now
        );

        return shipmentMapper.toResponse(savedShipment);
    }

    @Override
    public ShipmentResponse getShipmentById(UUID shipmentId) {

        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shipment not found: " + shipmentId
                ));

        return shipmentMapper.toResponse(shipment);
    }

    @Override
    public ShipmentResponse getShipmentByOrderId(UUID orderId) {

        Shipment shipment = shipmentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shipment not found for order: " + orderId
                ));

        return shipmentMapper.toResponse(shipment);
    }

    @Override
    public ShipmentResponse getShipmentByTrackingNumber(
            String trackingNumber) {

        Shipment shipment = shipmentRepository
                .findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shipment not found for tracking number: "
                                + trackingNumber
                ));

        return shipmentMapper.toResponse(shipment);
    }

    @Override
    @Transactional
    public ShipmentResponse updateShipmentStatus(
            UUID shipmentId,
            ShipmentStatus newStatus) {

        if (newStatus == null) {
            throw new BusinessException(
                    "Shipment status must not be null"
            );
        }

        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shipment not found: " + shipmentId
                ));

        ShipmentStatus currentStatus = shipment.getStatus();

        validateStatusTransition(currentStatus, newStatus);

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        shipment.setStatus(newStatus);
        shipment.setUpdatedAt(now);

        applyStatusTimestamp(
                shipment,
                newStatus,
                now
        );

        Shipment updatedShipment =
                shipmentRepository.save(shipment);

        createTrackingEvent(
                updatedShipment,
                newStatus,
                buildStatusDescription(newStatus),
                null,
                now
        );

        return shipmentMapper.toResponse(updatedShipment);
    }

    @Override
    public ShipmentTrackingResponse getShipmentTracking(
            UUID shipmentId) {

        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shipment not found: " + shipmentId
                ));

        List<ShipmentTrackingEventResponse> events =
                trackingEventRepository
                        .findAllByShipmentIdOrderByOccurredAtAsc(
                                shipmentId
                        )
                        .stream()
                        .map(this::toTrackingEventResponse)
                        .toList();

        return new ShipmentTrackingResponse(
                shipment.getId(),
                shipment.getTrackingNumber(),
                events
        );
    }

    private void createTrackingEvent(
            Shipment shipment,
            ShipmentStatus status,
            String description,
            String location,
            OffsetDateTime occurredAt) {

        OffsetDateTime createdAt =
                OffsetDateTime.now(ZoneOffset.UTC);

        ShipmentTrackingEvent event =
                ShipmentTrackingEvent.builder()
                        .id(UUID.randomUUID())
                        .shipmentId(shipment.getId())
                        .status(status)
                        .description(description)
                        .location(location)
                        .occurredAt(occurredAt)
                        .createdAt(createdAt)
                        .build();

        trackingEventRepository.save(event);
    }

    private ShipmentTrackingEventResponse toTrackingEventResponse(
            ShipmentTrackingEvent event) {

        return new ShipmentTrackingEventResponse(
                event.getId(),
                event.getShipmentId(),
                event.getStatus(),
                event.getDescription(),
                event.getLocation(),
                event.getOccurredAt(),
                event.getCreatedAt()
        );
    }

    private String buildStatusDescription(
            ShipmentStatus status) {

        return switch (status) {

            case CREATED ->
                    "Shipment created";

            case READY_FOR_PICKUP ->
                    "Shipment ready for pickup";

            case PICKED_UP ->
                    "Shipment picked up";

            case IN_TRANSIT ->
                    "Shipment in transit";

            case OUT_FOR_DELIVERY ->
                    "Shipment out for delivery";

            case DELIVERED ->
                    "Shipment delivered";

            case CANCELLED ->
                    "Shipment cancelled";

            case DELIVERY_FAILED ->
                    "Delivery attempt failed";

            case RETURN_INITIATED ->
                    "Shipment return initiated";

            case RETURN_IN_TRANSIT ->
                    "Shipment return in transit";

            case RETURNED ->
                    "Shipment returned";
        };
    }

    private void validateStatusTransition(
            ShipmentStatus currentStatus,
            ShipmentStatus newStatus) {

        if (currentStatus == newStatus) {
            throw new BusinessException(
                    "Shipment is already in status: " + currentStatus
            );
        }

        boolean allowed = switch (currentStatus) {

            case CREATED ->
                    newStatus == ShipmentStatus.READY_FOR_PICKUP
                            || newStatus == ShipmentStatus.CANCELLED;

            case READY_FOR_PICKUP ->
                    newStatus == ShipmentStatus.PICKED_UP
                            || newStatus == ShipmentStatus.CANCELLED;

            case PICKED_UP ->
                    newStatus == ShipmentStatus.IN_TRANSIT;

            case IN_TRANSIT ->
                    newStatus == ShipmentStatus.OUT_FOR_DELIVERY;

            case OUT_FOR_DELIVERY ->
                    newStatus == ShipmentStatus.DELIVERED
                            || newStatus == ShipmentStatus.DELIVERY_FAILED;

            case DELIVERY_FAILED ->
                    newStatus == ShipmentStatus.OUT_FOR_DELIVERY;

            case DELIVERED ->
                    newStatus == ShipmentStatus.RETURN_INITIATED;

            case RETURN_INITIATED ->
                    newStatus == ShipmentStatus.RETURN_IN_TRANSIT;

            case RETURN_IN_TRANSIT ->
                    newStatus == ShipmentStatus.RETURNED;

            case RETURNED, CANCELLED ->
                    false;
        };

        if (!allowed) {
            throw new BusinessException(
                    "Invalid shipment status transition from "
                            + currentStatus
                            + " to "
                            + newStatus
            );
        }
    }

    private void applyStatusTimestamp(
            Shipment shipment,
            ShipmentStatus newStatus,
            OffsetDateTime timestamp) {

        if (newStatus == ShipmentStatus.PICKED_UP) {
            shipment.setPickedUpAt(timestamp);
        }

        if (newStatus == ShipmentStatus.DELIVERED) {
            shipment.setDeliveredAt(timestamp);
        }
    }

    private void validateCreateRequest(
            CreateShipmentRequest request) {

        if (request == null) {
            throw new BusinessException(
                    "Shipment creation request must not be null"
            );
        }

        if (request.orderId() == null) {
            throw new BusinessException(
                    "Order ID is required"
            );
        }

        if (request.pickupAddress() == null ||
                request.pickupAddress().isBlank()) {

            throw new BusinessException(
                    "Pickup address is required"
            );
        }

        if (request.deliveryAddress() == null ||
                request.deliveryAddress().isBlank()) {

            throw new BusinessException(
                    "Delivery address is required"
            );
        }
    }

    private String generateTrackingNumber() {

        return "SHP-" +
                UUID.randomUUID()
                        .toString()
                        .replace("-", "")
                        .substring(0, 16)
                        .toUpperCase();
    }
}