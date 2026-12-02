package com.smartorderlogistics.logisticsservice.service.impl;

import com.smartorderlogistics.logisticsservice.dto.request.CreateShipmentRequest;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentResponse;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentTrackingResponse;
import com.smartorderlogistics.logisticsservice.entity.Shipment;
import com.smartorderlogistics.logisticsservice.entity.ShipmentTrackingEvent;
import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;
import com.smartorderlogistics.logisticsservice.exception.BusinessException;
import com.smartorderlogistics.logisticsservice.exception.ResourceNotFoundException;
import com.smartorderlogistics.logisticsservice.mapper.ShipmentMapper;
import com.smartorderlogistics.logisticsservice.repository.ShipmentRepository;
import com.smartorderlogistics.logisticsservice.repository.ShipmentTrackingEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShipmentServiceImplTest {

    @Mock
    private ShipmentRepository shipmentRepository;

    @Mock
    private ShipmentTrackingEventRepository trackingEventRepository;

    @Mock
    private ShipmentMapper shipmentMapper;

    @InjectMocks
    private ShipmentServiceImpl shipmentService;

    private UUID shipmentId;

    private UUID orderId;

    private Shipment shipment;

    private CreateShipmentRequest createRequest;

    private ShipmentResponse shipmentResponse;

    @BeforeEach
    void setUp() {

        shipmentId = UUID.randomUUID();

        orderId = UUID.randomUUID();

        createRequest = new CreateShipmentRequest(
                orderId,
                "Warehouse Address",
                "Customer Address",
                "DHL"
        );

        shipment = Shipment.builder()
                .id(shipmentId)
                .orderId(orderId)
                .trackingNumber("SHP-ABC123456789")
                .status(ShipmentStatus.CREATED)
                .carrierName("DHL")
                .pickupAddress("Warehouse Address")
                .deliveryAddress("Customer Address")
                .version(0L)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();

        shipmentResponse = new ShipmentResponse(
                shipmentId,
                orderId,
                "SHP-ABC123456789",
                ShipmentStatus.CREATED,
                "DHL",
                "Warehouse Address",
                "Customer Address",
                null,
                null,
                null,
                shipment.getCreatedAt(),
                shipment.getUpdatedAt()
        );
    }

    // ============================================================
    // CREATE SHIPMENT
    // ============================================================

    @Test
    void createShipment_shouldCreateShipmentSuccessfully() {

        when(shipmentRepository.existsByOrderId(orderId))
                .thenReturn(false);

        when(shipmentMapper.toEntity(createRequest))
                .thenReturn(shipment);

        when(shipmentRepository.save(any(Shipment.class)))
                .thenReturn(shipment);

        when(shipmentMapper.toResponse(shipment))
                .thenReturn(shipmentResponse);

        ShipmentResponse result =
                shipmentService.createShipment(createRequest);

        assertNotNull(result);

        assertEquals(
                shipmentId,
                result.id()
        );

        assertEquals(
                orderId,
                result.orderId()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                result.status()
        );

        assertEquals(
                "DHL",
                result.carrierName()
        );

        verify(shipmentRepository)
                .existsByOrderId(orderId);

        verify(shipmentRepository)
                .save(any(Shipment.class));

        verify(trackingEventRepository)
                .save(any(ShipmentTrackingEvent.class));

        verify(shipmentMapper)
                .toResponse(shipment);
    }

    @Test
    void createShipment_shouldGenerateTrackingNumber() {

        when(shipmentRepository.existsByOrderId(orderId))
                .thenReturn(false);

        Shipment newShipment = Shipment.builder()
                .orderId(orderId)
                .pickupAddress("Warehouse Address")
                .deliveryAddress("Customer Address")
                .build();

        when(shipmentMapper.toEntity(createRequest))
                .thenReturn(newShipment);

        when(shipmentRepository.save(any(Shipment.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        when(shipmentMapper.toResponse(any(Shipment.class)))
                .thenReturn(shipmentResponse);

        shipmentService.createShipment(createRequest);

        ArgumentCaptor<Shipment> captor =
                ArgumentCaptor.forClass(Shipment.class);

        verify(shipmentRepository)
                .save(captor.capture());

        Shipment savedShipment =
                captor.getValue();

        /*
         * These fields are owned by ShipmentServiceImpl.
         */
        assertNotNull(
                savedShipment.getTrackingNumber()
        );

        assertTrue(
                savedShipment.getTrackingNumber()
                        .startsWith("SHP-")
        );

        assertEquals(
                ShipmentStatus.CREATED,
                savedShipment.getStatus()
        );

        /*
         * ID, createdAt, updatedAt and version are
         * JPA lifecycle/persistence concerns.
         *
         * They are intentionally verified in
         * ShipmentIntegrationTest rather than this
         * Mockito unit test.
         */
    }

    @Test
    void createShipment_shouldRejectDuplicateOrder() {

        when(shipmentRepository.existsByOrderId(orderId))
                .thenReturn(true);

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> shipmentService.createShipment(createRequest)
                );

        assertEquals(
                "Shipment already exists for order: " + orderId,
                exception.getMessage()
        );

        verify(
                shipmentRepository,
                never()
        ).save(any(Shipment.class));

        verify(
                trackingEventRepository,
                never()
        ).save(any(ShipmentTrackingEvent.class));
    }

    @Test
    void createShipment_shouldRejectNullRequest() {

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> shipmentService.createShipment(null)
                );

        assertEquals(
                "Shipment creation request must not be null",
                exception.getMessage()
        );

        verifyNoInteractions(
                shipmentRepository,
                shipmentMapper,
                trackingEventRepository
        );
    }

    @Test
    void createShipment_shouldRejectMissingOrderId() {

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        null,
                        "Warehouse Address",
                        "Customer Address",
                        "DHL"
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> shipmentService.createShipment(request)
                );

        assertEquals(
                "Order ID is required",
                exception.getMessage()
        );
    }

    @Test
    void createShipment_shouldRejectBlankPickupAddress() {

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        orderId,
                        "   ",
                        "Customer Address",
                        "DHL"
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> shipmentService.createShipment(request)
                );

        assertEquals(
                "Pickup address is required",
                exception.getMessage()
        );
    }

    @Test
    void createShipment_shouldRejectBlankDeliveryAddress() {

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        orderId,
                        "Warehouse Address",
                        "   ",
                        "DHL"
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> shipmentService.createShipment(request)
                );

        assertEquals(
                "Delivery address is required",
                exception.getMessage()
        );
    }

    // ============================================================
    // GET SHIPMENT BY ID
    // ============================================================

    @Test
    void getShipmentById_shouldReturnShipment() {

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.of(shipment));

        when(shipmentMapper.toResponse(shipment))
                .thenReturn(shipmentResponse);

        ShipmentResponse result =
                shipmentService.getShipmentById(shipmentId);

        assertNotNull(result);

        assertEquals(
                shipmentId,
                result.id()
        );

        verify(shipmentRepository)
                .findById(shipmentId);

        verify(shipmentMapper)
                .toResponse(shipment);
    }

    @Test
    void getShipmentById_shouldThrowWhenShipmentNotFound() {

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(
                        ResourceNotFoundException.class,
                        () -> shipmentService.getShipmentById(shipmentId)
                );

        assertEquals(
                "Shipment not found: " + shipmentId,
                exception.getMessage()
        );
    }

    // ============================================================
    // GET SHIPMENT BY ORDER ID
    // ============================================================

    @Test
    void getShipmentByOrderId_shouldReturnShipment() {

        when(shipmentRepository.findByOrderId(orderId))
                .thenReturn(Optional.of(shipment));

        when(shipmentMapper.toResponse(shipment))
                .thenReturn(shipmentResponse);

        ShipmentResponse result =
                shipmentService.getShipmentByOrderId(orderId);

        assertNotNull(result);

        assertEquals(
                orderId,
                result.orderId()
        );

        verify(shipmentRepository)
                .findByOrderId(orderId);
    }

    @Test
    void getShipmentByOrderId_shouldThrowWhenShipmentNotFound() {

        when(shipmentRepository.findByOrderId(orderId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(
                        ResourceNotFoundException.class,
                        () -> shipmentService.getShipmentByOrderId(orderId)
                );

        assertEquals(
                "Shipment not found for order: " + orderId,
                exception.getMessage()
        );
    }

    // ============================================================
    // GET SHIPMENT BY TRACKING NUMBER
    // ============================================================

    @Test
    void getShipmentByTrackingNumber_shouldReturnShipment() {

        String trackingNumber =
                "SHP-ABC123456789";

        when(
                shipmentRepository
                        .findByTrackingNumber(trackingNumber)
        ).thenReturn(Optional.of(shipment));

        when(shipmentMapper.toResponse(shipment))
                .thenReturn(shipmentResponse);

        ShipmentResponse result =
                shipmentService.getShipmentByTrackingNumber(
                        trackingNumber
                );

        assertNotNull(result);

        assertEquals(
                trackingNumber,
                result.trackingNumber()
        );
    }

    @Test
    void getShipmentByTrackingNumber_shouldThrowWhenNotFound() {

        String trackingNumber =
                "SHP-NOTFOUND";

        when(
                shipmentRepository
                        .findByTrackingNumber(trackingNumber)
        ).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(
                        ResourceNotFoundException.class,
                        () ->
                                shipmentService
                                        .getShipmentByTrackingNumber(
                                                trackingNumber
                                        )
                );

        assertEquals(
                "Shipment not found for tracking number: "
                        + trackingNumber,
                exception.getMessage()
        );
    }

    // ============================================================
    // STATUS TRANSITIONS
    // ============================================================

    @Test
    void updateShipmentStatus_shouldMoveCreatedToReadyForPickup() {

        shipment.setStatus(
                ShipmentStatus.CREATED
        );

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.of(shipment));

        when(shipmentRepository.save(shipment))
                .thenReturn(shipment);

        when(shipmentMapper.toResponse(shipment))
                .thenReturn(shipmentResponse);

        ShipmentResponse result =
                shipmentService.updateShipmentStatus(
                        shipmentId,
                        ShipmentStatus.READY_FOR_PICKUP
                );

        assertNotNull(result);

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                shipment.getStatus()
        );

        verify(trackingEventRepository)
                .save(any(ShipmentTrackingEvent.class));
    }

    @Test
    void updateShipmentStatus_shouldSetPickedUpTimestamp() {

        shipment.setStatus(
                ShipmentStatus.READY_FOR_PICKUP
        );

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.of(shipment));

        when(shipmentRepository.save(shipment))
                .thenReturn(shipment);

        when(shipmentMapper.toResponse(shipment))
                .thenReturn(shipmentResponse);

        shipmentService.updateShipmentStatus(
                shipmentId,
                ShipmentStatus.PICKED_UP
        );

        assertNotNull(
                shipment.getPickedUpAt()
        );

        assertEquals(
                ShipmentStatus.PICKED_UP,
                shipment.getStatus()
        );
    }

    @Test
    void updateShipmentStatus_shouldSetDeliveredTimestamp() {

        shipment.setStatus(
                ShipmentStatus.OUT_FOR_DELIVERY
        );

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.of(shipment));

        when(shipmentRepository.save(shipment))
                .thenReturn(shipment);

        when(shipmentMapper.toResponse(shipment))
                .thenReturn(shipmentResponse);

        shipmentService.updateShipmentStatus(
                shipmentId,
                ShipmentStatus.DELIVERED
        );

        assertNotNull(
                shipment.getDeliveredAt()
        );

        assertEquals(
                ShipmentStatus.DELIVERED,
                shipment.getStatus()
        );
    }

    @ParameterizedTest
    @MethodSource("validTransitions")
    void updateShipmentStatus_shouldAllowValidTransitions(
            ShipmentStatus currentStatus,
            ShipmentStatus newStatus) {

        shipment.setStatus(currentStatus);

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.of(shipment));

        when(shipmentRepository.save(shipment))
                .thenReturn(shipment);

        when(shipmentMapper.toResponse(shipment))
                .thenReturn(shipmentResponse);

        ShipmentResponse result =
                shipmentService.updateShipmentStatus(
                        shipmentId,
                        newStatus
                );

        assertNotNull(result);

        assertEquals(
                newStatus,
                shipment.getStatus()
        );

        verify(trackingEventRepository)
                .save(any(ShipmentTrackingEvent.class));
    }

    private static Stream<Arguments> validTransitions() {

        return Stream.of(
                Arguments.of(
                        ShipmentStatus.CREATED,
                        ShipmentStatus.READY_FOR_PICKUP
                ),
                Arguments.of(
                        ShipmentStatus.CREATED,
                        ShipmentStatus.CANCELLED
                ),
                Arguments.of(
                        ShipmentStatus.READY_FOR_PICKUP,
                        ShipmentStatus.PICKED_UP
                ),
                Arguments.of(
                        ShipmentStatus.READY_FOR_PICKUP,
                        ShipmentStatus.CANCELLED
                ),
                Arguments.of(
                        ShipmentStatus.PICKED_UP,
                        ShipmentStatus.IN_TRANSIT
                ),
                Arguments.of(
                        ShipmentStatus.IN_TRANSIT,
                        ShipmentStatus.OUT_FOR_DELIVERY
                ),
                Arguments.of(
                        ShipmentStatus.OUT_FOR_DELIVERY,
                        ShipmentStatus.DELIVERED
                ),
                Arguments.of(
                        ShipmentStatus.OUT_FOR_DELIVERY,
                        ShipmentStatus.DELIVERY_FAILED
                ),
                Arguments.of(
                        ShipmentStatus.DELIVERY_FAILED,
                        ShipmentStatus.OUT_FOR_DELIVERY
                ),
                Arguments.of(
                        ShipmentStatus.DELIVERED,
                        ShipmentStatus.RETURN_INITIATED
                ),
                Arguments.of(
                        ShipmentStatus.RETURN_INITIATED,
                        ShipmentStatus.RETURN_IN_TRANSIT
                ),
                Arguments.of(
                        ShipmentStatus.RETURN_IN_TRANSIT,
                        ShipmentStatus.RETURNED
                )
        );
    }

    @ParameterizedTest
    @MethodSource("invalidTransitions")
    void updateShipmentStatus_shouldRejectInvalidTransitions(
            ShipmentStatus currentStatus,
            ShipmentStatus newStatus) {

        shipment.setStatus(currentStatus);

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.of(shipment));

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () ->
                                shipmentService
                                        .updateShipmentStatus(
                                                shipmentId,
                                                newStatus
                                        )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Invalid shipment status transition"
                        )
        );

        verify(
                shipmentRepository,
                never()
        ).save(any(Shipment.class));

        verify(
                trackingEventRepository,
                never()
        ).save(any(ShipmentTrackingEvent.class));
    }

    private static Stream<Arguments> invalidTransitions() {

        return Stream.of(
                Arguments.of(
                        ShipmentStatus.CREATED,
                        ShipmentStatus.PICKED_UP
                ),
                Arguments.of(
                        ShipmentStatus.CREATED,
                        ShipmentStatus.DELIVERED
                ),
                Arguments.of(
                        ShipmentStatus.READY_FOR_PICKUP,
                        ShipmentStatus.IN_TRANSIT
                ),
                Arguments.of(
                        ShipmentStatus.PICKED_UP,
                        ShipmentStatus.DELIVERED
                ),
                Arguments.of(
                        ShipmentStatus.IN_TRANSIT,
                        ShipmentStatus.DELIVERED
                ),
                Arguments.of(
                        ShipmentStatus.DELIVERED,
                        ShipmentStatus.CANCELLED
                ),
                Arguments.of(
                        ShipmentStatus.RETURNED,
                        ShipmentStatus.DELIVERED
                ),
                Arguments.of(
                        ShipmentStatus.CANCELLED,
                        ShipmentStatus.READY_FOR_PICKUP
                )
        );
    }

    @Test
    void updateShipmentStatus_shouldRejectSameStatus() {

        shipment.setStatus(
                ShipmentStatus.CREATED
        );

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.of(shipment));

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () ->
                                shipmentService
                                        .updateShipmentStatus(
                                                shipmentId,
                                                ShipmentStatus.CREATED
                                        )
                );

        assertEquals(
                "Shipment is already in status: CREATED",
                exception.getMessage()
        );

        verify(
                shipmentRepository,
                never()
        ).save(any(Shipment.class));

        verify(
                trackingEventRepository,
                never()
        ).save(any(ShipmentTrackingEvent.class));
    }

    @Test
    void updateShipmentStatus_shouldRejectNullStatus() {

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () ->
                                shipmentService
                                        .updateShipmentStatus(
                                                shipmentId,
                                                null
                                        )
                );

        assertEquals(
                "Shipment status must not be null",
                exception.getMessage()
        );

        verifyNoInteractions(
                shipmentRepository,
                trackingEventRepository,
                shipmentMapper
        );
    }

    @Test
    void updateShipmentStatus_shouldThrowWhenShipmentNotFound() {

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(
                        ResourceNotFoundException.class,
                        () ->
                                shipmentService
                                        .updateShipmentStatus(
                                                shipmentId,
                                                ShipmentStatus.READY_FOR_PICKUP
                                        )
                );

        assertEquals(
                "Shipment not found: " + shipmentId,
                exception.getMessage()
        );

        verify(
                trackingEventRepository,
                never()
        ).save(any(ShipmentTrackingEvent.class));
    }

    // ============================================================
    // TRACKING HISTORY
    // ============================================================

    @Test
    void getShipmentTracking_shouldReturnTrackingHistory() {

        ShipmentTrackingEvent createdEvent =
                ShipmentTrackingEvent.builder()
                        .id(UUID.randomUUID())
                        .shipmentId(shipmentId)
                        .status(ShipmentStatus.CREATED)
                        .description("Shipment created")
                        .location(null)
                        .occurredAt(OffsetDateTime.now())
                        .createdAt(OffsetDateTime.now())
                        .build();

        ShipmentTrackingEvent pickupEvent =
                ShipmentTrackingEvent.builder()
                        .id(UUID.randomUUID())
                        .shipmentId(shipmentId)
                        .status(ShipmentStatus.PICKED_UP)
                        .description("Shipment picked up")
                        .location("Warehouse")
                        .occurredAt(OffsetDateTime.now())
                        .createdAt(OffsetDateTime.now())
                        .build();

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.of(shipment));

        when(
                trackingEventRepository
                        .findAllByShipmentIdOrderByOccurredAtAsc(
                                shipmentId
                        )
        ).thenReturn(
                List.of(
                        createdEvent,
                        pickupEvent
                )
        );

        ShipmentTrackingResponse result =
                shipmentService.getShipmentTracking(
                        shipmentId
                );

        assertNotNull(result);

        assertEquals(
                shipmentId,
                result.shipmentId()
        );

        assertEquals(
                shipment.getTrackingNumber(),
                result.trackingNumber()
        );

        assertEquals(
                2,
                result.events().size()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                result.events().get(0).status()
        );

        assertEquals(
                ShipmentStatus.PICKED_UP,
                result.events().get(1).status()
        );
    }

    @Test
    void getShipmentTracking_shouldThrowWhenShipmentNotFound() {

        when(shipmentRepository.findById(shipmentId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(
                        ResourceNotFoundException.class,
                        () ->
                                shipmentService
                                        .getShipmentTracking(
                                                shipmentId
                                        )
                );

        assertEquals(
                "Shipment not found: " + shipmentId,
                exception.getMessage()
        );

        verify(
                trackingEventRepository,
                never()
        ).findAllByShipmentIdOrderByOccurredAtAsc(any());
    }
}