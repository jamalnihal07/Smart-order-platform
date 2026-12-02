package com.smartorderlogistics.logisticsservice.integration;

import com.smartorderlogistics.logisticsservice.dto.request.CreateShipmentRequest;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentResponse;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentTrackingResponse;
import com.smartorderlogistics.logisticsservice.entity.Shipment;
import com.smartorderlogistics.logisticsservice.entity.ShipmentTrackingEvent;
import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;
import com.smartorderlogistics.logisticsservice.exception.BusinessException;
import com.smartorderlogistics.logisticsservice.repository.ShipmentRepository;
import com.smartorderlogistics.logisticsservice.repository.ShipmentTrackingEventRepository;
import com.smartorderlogistics.logisticsservice.service.ShipmentService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ShipmentIntegrationTest {

    @Autowired
    private ShipmentService shipmentService;

    @Autowired
    private ShipmentRepository shipmentRepository;

    @Autowired
    private ShipmentTrackingEventRepository trackingEventRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private org.springframework.transaction.PlatformTransactionManager transactionManager;

    private UUID orderId;

    @BeforeEach
    void setUp() {
        orderId = UUID.randomUUID();
    }

    // ============================================================
    // CREATE
    // ============================================================

    @Test
    void createShipment_shouldPersistShipmentAndTrackingEvent() {

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        orderId,
                        "Warehouse Address",
                        "Customer Address",
                        "DHL"
                );

        ShipmentResponse response =
                shipmentService.createShipment(request);

        assertNotNull(response);

        assertNotNull(response.id());

        assertEquals(
                orderId,
                response.orderId()
        );

        assertNotNull(
                response.trackingNumber()
        );

        assertTrue(
                response.trackingNumber()
                        .startsWith("SHP-")
        );

        assertEquals(
                ShipmentStatus.CREATED,
                response.status()
        );

        Shipment persistedShipment =
                shipmentRepository.findById(
                        response.id()
                ).orElseThrow();

        assertEquals(
                orderId,
                persistedShipment.getOrderId()
        );

        assertEquals(
                response.trackingNumber(),
                persistedShipment.getTrackingNumber()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                persistedShipment.getStatus()
        );

        assertNotNull(
                persistedShipment.getCreatedAt()
        );

        assertNotNull(
                persistedShipment.getUpdatedAt()
        );

        assertNotNull(
                persistedShipment.getVersion()
        );

        assertEquals(
                0L,
                persistedShipment.getVersion()
        );

        List<ShipmentTrackingEvent> events =
                trackingEventRepository
                        .findAllByShipmentIdOrderByOccurredAtAsc(
                                response.id()
                        );

        assertEquals(
                1,
                events.size()
        );

        ShipmentTrackingEvent event =
                events.get(0);

        assertEquals(
                response.id(),
                event.getShipmentId()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                event.getStatus()
        );

        assertEquals(
                "Shipment created",
                event.getDescription()
        );
    }

    // ============================================================
    // GET BY ID
    // ============================================================

    @Test
    void getShipmentById_shouldReadPersistedShipment() {

        ShipmentResponse created =
                createShipment();

        ShipmentResponse response =
                shipmentService.getShipmentById(
                        created.id()
                );

        assertNotNull(response);

        assertEquals(
                created.id(),
                response.id()
        );

        assertEquals(
                orderId,
                response.orderId()
        );

        assertEquals(
                created.trackingNumber(),
                response.trackingNumber()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                response.status()
        );
    }

    // ============================================================
    // GET BY ORDER ID
    // ============================================================

    @Test
    void getShipmentByOrderId_shouldReadPersistedShipment() {

        ShipmentResponse created =
                createShipment();

        ShipmentResponse response =
                shipmentService.getShipmentByOrderId(
                        orderId
                );

        assertNotNull(response);

        assertEquals(
                created.id(),
                response.id()
        );

        assertEquals(
                orderId,
                response.orderId()
        );
    }

    // ============================================================
    // GET BY TRACKING NUMBER
    // ============================================================

    @Test
    void getShipmentByTrackingNumber_shouldReadPersistedShipment() {

        ShipmentResponse created =
                createShipment();

        ShipmentResponse response =
                shipmentService.getShipmentByTrackingNumber(
                        created.trackingNumber()
                );

        assertNotNull(response);

        assertEquals(
                created.id(),
                response.id()
        );

        assertEquals(
                created.trackingNumber(),
                response.trackingNumber()
        );
    }

    // ============================================================
    // UPDATE STATUS
    // ============================================================

    @Test
    void updateShipmentStatus_shouldPersistStatusAndTrackingEvent() {

        ShipmentResponse created =
                createShipment();

        ShipmentResponse updated =
                shipmentService.updateShipmentStatus(
                        created.id(),
                        ShipmentStatus.READY_FOR_PICKUP
                );

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                updated.status()
        );

        entityManager.flush();
        entityManager.clear();

        Shipment persistedShipment =
                shipmentRepository.findById(
                        created.id()
                ).orElseThrow();

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                persistedShipment.getStatus()
        );

        assertNotNull(
                persistedShipment.getUpdatedAt()
        );

        assertEquals(
                1L,
                persistedShipment.getVersion()
        );

        List<ShipmentTrackingEvent> events =
                trackingEventRepository
                        .findAllByShipmentIdOrderByOccurredAtAsc(
                                created.id()
                        );

        assertEquals(
                2,
                events.size()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                events.get(0).getStatus()
        );

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                events.get(1).getStatus()
        );
    }

    // ============================================================
    // COMPLETE LIFECYCLE
    // ============================================================

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shipment_shouldPersistCompleteLifecycle() {

        ShipmentResponse created =
                createShipment();

        UUID shipmentId =
                created.id();

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(
                        transactionManager
                );

        transactionTemplate.setPropagationBehavior(
                org.springframework.transaction.TransactionDefinition
                        .PROPAGATION_REQUIRES_NEW
        );

        ShipmentResponse readyForPickup =
                transactionTemplate.execute(
                        status ->
                                shipmentService.updateShipmentStatus(
                                        shipmentId,
                                        ShipmentStatus.READY_FOR_PICKUP
                                )
                );

        assertNotNull(readyForPickup);

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                readyForPickup.status()
        );

        ShipmentResponse pickedUp =
                transactionTemplate.execute(
                        status ->
                                shipmentService.updateShipmentStatus(
                                        shipmentId,
                                        ShipmentStatus.PICKED_UP
                                )
                );

        assertNotNull(pickedUp);

        assertEquals(
                ShipmentStatus.PICKED_UP,
                pickedUp.status()
        );

        ShipmentResponse inTransit =
                transactionTemplate.execute(
                        status ->
                                shipmentService.updateShipmentStatus(
                                        shipmentId,
                                        ShipmentStatus.IN_TRANSIT
                                )
                );

        assertNotNull(inTransit);

        assertEquals(
                ShipmentStatus.IN_TRANSIT,
                inTransit.status()
        );

        ShipmentResponse outForDelivery =
                transactionTemplate.execute(
                        status ->
                                shipmentService.updateShipmentStatus(
                                        shipmentId,
                                        ShipmentStatus.OUT_FOR_DELIVERY
                                )
                );

        assertNotNull(outForDelivery);

        assertEquals(
                ShipmentStatus.OUT_FOR_DELIVERY,
                outForDelivery.status()
        );

        ShipmentResponse delivered =
                transactionTemplate.execute(
                        status ->
                                shipmentService.updateShipmentStatus(
                                        shipmentId,
                                        ShipmentStatus.DELIVERED
                                )
                );

        assertNotNull(delivered);

        assertEquals(
                ShipmentStatus.DELIVERED,
                delivered.status()
        );

        Shipment persistedShipment =
                transactionTemplate.execute(
                        status ->
                                shipmentRepository.findById(
                                        shipmentId
                                ).orElseThrow()
                );

        assertEquals(
                ShipmentStatus.DELIVERED,
                persistedShipment.getStatus()
        );

        assertEquals(
                5L,
                persistedShipment.getVersion()
        );

        List<ShipmentTrackingEvent> events =
                transactionTemplate.execute(
                        status ->
                                trackingEventRepository
                                        .findAllByShipmentIdOrderByOccurredAtAsc(
                                                shipmentId
                                        )
                );

        assertNotNull(events);

        assertEquals(
                6,
                events.size()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                events.get(0).getStatus()
        );

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                events.get(1).getStatus()
        );

        assertEquals(
                ShipmentStatus.PICKED_UP,
                events.get(2).getStatus()
        );

        assertEquals(
                ShipmentStatus.IN_TRANSIT,
                events.get(3).getStatus()
        );

        assertEquals(
                ShipmentStatus.OUT_FOR_DELIVERY,
                events.get(4).getStatus()
        );

        assertEquals(
                ShipmentStatus.DELIVERED,
                events.get(5).getStatus()
        );
    }

    // ============================================================
    // TRACKING HISTORY
    // ============================================================

    @Test
    void getShipmentTracking_shouldReturnPersistedTrackingHistory() {

        ShipmentResponse created =
                createShipment();

        shipmentService.updateShipmentStatus(
                created.id(),
                ShipmentStatus.READY_FOR_PICKUP
        );

        ShipmentTrackingResponse tracking =
                shipmentService.getShipmentTracking(
                        created.id()
                );

        assertNotNull(tracking);

        assertEquals(
                created.id(),
                tracking.shipmentId()
        );

        assertEquals(
                created.trackingNumber(),
                tracking.trackingNumber()
        );

        assertEquals(
                2,
                tracking.events().size()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                tracking.events()
                        .get(0)
                        .status()
        );

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                tracking.events()
                        .get(1)
                        .status()
        );
    }

    // ============================================================
    // INVALID STATUS TRANSITION
    // ============================================================

    @Test
    void invalidStatusTransition_shouldNotModifyDatabase() {

        ShipmentResponse created =
                createShipment();

        UUID shipmentId =
                created.id();

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () ->
                                shipmentService
                                        .updateShipmentStatus(
                                                shipmentId,
                                                ShipmentStatus.DELIVERED
                                        )
                );

        assertTrue(
                exception.getMessage()
                        .contains(
                                "Invalid shipment status transition"
                        )
        );

        Shipment persistedShipment =
                shipmentRepository.findById(
                        shipmentId
                ).orElseThrow();

        assertEquals(
                ShipmentStatus.CREATED,
                persistedShipment.getStatus()
        );

        List<ShipmentTrackingEvent> events =
                trackingEventRepository
                        .findAllByShipmentIdOrderByOccurredAtAsc(
                                shipmentId
                        );

        assertEquals(
                1,
                events.size()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                events.get(0).getStatus()
        );
    }

    // ============================================================
    // DUPLICATE ORDER
    // ============================================================

    @Test
    void duplicateOrder_shouldBeRejected() {

        ShipmentResponse firstShipment =
                createShipment();

        UUID shipmentId =
                firstShipment.id();

        CreateShipmentRequest secondRequest =
                new CreateShipmentRequest(
                        orderId,
                        "Another Warehouse",
                        "Another Customer",
                        "FedEx"
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () ->
                                shipmentService
                                        .createShipment(
                                                secondRequest
                                        )
                );

        assertEquals(
                "Shipment already exists for order: "
                        + orderId,
                exception.getMessage()
        );

        /*
         * Do not use shipmentRepository.count() here.
         *
         * Other integration tests may have committed shipments
         * because some tests intentionally use REQUIRES_NEW
         * transactions.
         *
         * We only care about the shipment belonging to this
         * specific order.
         */
        Shipment persistedShipment =
                shipmentRepository.findById(
                        shipmentId
                ).orElseThrow();

        assertEquals(
                orderId,
                persistedShipment.getOrderId()
        );

        assertEquals(
                firstShipment.trackingNumber(),
                persistedShipment.getTrackingNumber()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                persistedShipment.getStatus()
        );

        /*
         * Verify that exactly one tracking event exists for
         * this shipment, rather than counting all events in
         * the database.
         */
        List<ShipmentTrackingEvent> events =
                trackingEventRepository
                        .findAllByShipmentIdOrderByOccurredAtAsc(
                                shipmentId
                        );

        assertEquals(
                1,
                events.size()
        );

        assertEquals(
                ShipmentStatus.CREATED,
                events.get(0).getStatus()
        );

        assertEquals(
                "Shipment created",
                events.get(0).getDescription()
        );
    }

    // ============================================================
    // TRACKING EVENT CONSISTENCY
    // ============================================================

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void completeLifecycle_shouldCreateExactlyOneEventPerStatus() {

        ShipmentResponse created =
                createShipment();

        UUID shipmentId =
                created.id();

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(
                        transactionManager
                );

        transactionTemplate.setPropagationBehavior(
                org.springframework.transaction.TransactionDefinition
                        .PROPAGATION_REQUIRES_NEW
        );

        transactionTemplate.execute(
                status -> {
                    shipmentService.updateShipmentStatus(
                            shipmentId,
                            ShipmentStatus.READY_FOR_PICKUP
                    );
                    return null;
                }
        );

        transactionTemplate.execute(
                status -> {
                    shipmentService.updateShipmentStatus(
                            shipmentId,
                            ShipmentStatus.PICKED_UP
                    );
                    return null;
                }
        );

        transactionTemplate.execute(
                status -> {
                    shipmentService.updateShipmentStatus(
                            shipmentId,
                            ShipmentStatus.IN_TRANSIT
                    );
                    return null;
                }
        );

        transactionTemplate.execute(
                status -> {
                    shipmentService.updateShipmentStatus(
                            shipmentId,
                            ShipmentStatus.OUT_FOR_DELIVERY
                    );
                    return null;
                }
        );

        transactionTemplate.execute(
                status -> {
                    shipmentService.updateShipmentStatus(
                            shipmentId,
                            ShipmentStatus.DELIVERED
                    );
                    return null;
                }
        );

        List<ShipmentTrackingEvent> events =
                transactionTemplate.execute(
                        status ->
                                trackingEventRepository
                                        .findAllByShipmentIdOrderByOccurredAtAsc(
                                                shipmentId
                                        )
                );

        assertNotNull(events);

        assertEquals(
                6,
                events.size()
        );

        for (ShipmentTrackingEvent event : events) {

            assertEquals(
                    shipmentId,
                    event.getShipmentId()
            );

            assertNotNull(
                    event.getOccurredAt()
            );

            assertNotNull(
                    event.getCreatedAt()
            );
        }

        assertEquals(
                ShipmentStatus.CREATED,
                events.get(0).getStatus()
        );

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                events.get(1).getStatus()
        );

        assertEquals(
                ShipmentStatus.PICKED_UP,
                events.get(2).getStatus()
        );

        assertEquals(
                ShipmentStatus.IN_TRANSIT,
                events.get(3).getStatus()
        );

        assertEquals(
                ShipmentStatus.OUT_FOR_DELIVERY,
                events.get(4).getStatus()
        );

        assertEquals(
                ShipmentStatus.DELIVERED,
                events.get(5).getStatus()
        );
    }

    // ============================================================
    // OPTIMISTIC LOCKING
    // ============================================================

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shipment_shouldUseOptimisticLocking() {

        ShipmentResponse created =
                createShipment();

        UUID shipmentId =
                created.id();

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(
                        transactionManager
                );

        transactionTemplate.setPropagationBehavior(
                org.springframework.transaction.TransactionDefinition
                        .PROPAGATION_REQUIRES_NEW
        );

        Shipment staleInstance =
                transactionTemplate.execute(
                        status ->
                                shipmentRepository.findById(
                                        shipmentId
                                ).orElseThrow()
                );

        assertNotNull(staleInstance);

        assertEquals(
                0L,
                staleInstance.getVersion()
        );

        transactionTemplate.execute(
                status -> {

                    Shipment currentInstance =
                            shipmentRepository.findById(
                                    shipmentId
                            ).orElseThrow();

                    assertEquals(
                            0L,
                            currentInstance.getVersion()
                    );

                    currentInstance.setStatus(
                            ShipmentStatus.READY_FOR_PICKUP
                    );

                    currentInstance.setUpdatedAt(
                            OffsetDateTime.now(
                                    ZoneOffset.UTC
                            )
                    );

                    shipmentRepository.save(
                            currentInstance
                    );

                    entityManager.flush();

                    return null;
                }
        );

        Shipment refreshed =
                transactionTemplate.execute(
                        status ->
                                shipmentRepository.findById(
                                        shipmentId
                                ).orElseThrow()
                );

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                refreshed.getStatus()
        );

        assertEquals(
                1L,
                refreshed.getVersion()
        );

        assertThrows(
                org.springframework.orm.ObjectOptimisticLockingFailureException.class,
                () ->
                        transactionTemplate.execute(
                                status -> {

                                    staleInstance.setStatus(
                                            ShipmentStatus.CANCELLED
                                    );

                                    staleInstance.setUpdatedAt(
                                            OffsetDateTime.now(
                                                    ZoneOffset.UTC
                                            )
                                    );

                                    shipmentRepository.save(
                                            staleInstance
                                    );

                                    entityManager.flush();

                                    return null;
                                }
                        )
        );

        Shipment finalShipment =
                transactionTemplate.execute(
                        status ->
                                shipmentRepository.findById(
                                        shipmentId
                                ).orElseThrow()
                );

        assertEquals(
                ShipmentStatus.READY_FOR_PICKUP,
                finalShipment.getStatus()
        );

        assertEquals(
                1L,
                finalShipment.getVersion()
        );
    }

    // ============================================================
    // HELPER
    // ============================================================

    private ShipmentResponse createShipment() {

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        orderId,
                        "Warehouse Address",
                        "Customer Address",
                        "DHL"
                );

        return shipmentService.createShipment(
                request
        );
    }
}