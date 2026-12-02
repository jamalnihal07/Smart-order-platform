package com.smartorderlogistics.logisticsservice.controller;

import com.smartorderlogistics.logisticsservice.config.ShipmentControllerTestSecurityConfig;
import com.smartorderlogistics.logisticsservice.dto.request.CreateShipmentRequest;
import com.smartorderlogistics.logisticsservice.dto.request.UpdateShipmentStatusRequest;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentResponse;
import com.smartorderlogistics.logisticsservice.dto.response.ShipmentTrackingResponse;
import com.smartorderlogistics.logisticsservice.enums.ShipmentStatus;
import com.smartorderlogistics.logisticsservice.service.ShipmentService;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(ShipmentController.class)
@Import(ShipmentControllerTestSecurityConfig.class)
class ShipmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ShipmentService shipmentService;

    @MockitoBean
    private JwtDecoder jwtDecoder;


    /*
     * ============================================================
     * UNAUTHENTICATED REQUESTS
     * ============================================================
     */

    @Test
    void getShipmentById_withoutAuthentication_shouldReturn401()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();

        mockMvc.perform(
                        get(
                                "/api/v1/shipments/{shipmentId}",
                                shipmentId
                        )
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }


    @Test
    void createShipment_withoutAuthentication_shouldReturn401()
            throws Exception {

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        UUID.randomUUID(),
                        "Warehouse Address",
                        "Customer Address",
                        "DHL"
                );

        mockMvc.perform(
                        post("/api/v1/shipments")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }


    @Test
    void updateShipmentStatus_withoutAuthentication_shouldReturn401()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();

        UpdateShipmentStatusRequest request =
                new UpdateShipmentStatusRequest(
                        ShipmentStatus.READY_FOR_PICKUP
                );

        mockMvc.perform(
                        patch(
                                "/api/v1/shipments/{shipmentId}/status",
                                shipmentId
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }


    /*
     * ============================================================
     * GET SHIPMENT BY ID
     * ============================================================
     */

    @Test
    void getShipmentById_user_shouldReturn200()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        ShipmentResponse response =
                new ShipmentResponse(
                        shipmentId,
                        orderId,
                        "SHP-1234567890ABCDEF",
                        ShipmentStatus.CREATED,
                        "DHL",
                        "Warehouse Address",
                        "Customer Address",
                        null,
                        null,
                        null,
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                );

        when(
                shipmentService.getShipmentById(shipmentId)
        ).thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/shipments/{shipmentId}",
                                shipmentId
                        )
                                .with(
                                        user("customer")
                                                .roles("USER")
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.id")
                                .value(shipmentId.toString())
                )
                .andExpect(
                        jsonPath("$.orderId")
                                .value(orderId.toString())
                )
                .andExpect(
                        jsonPath("$.trackingNumber")
                                .value(
                                        "SHP-1234567890ABCDEF"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value("CREATED")
                );

        verify(
                shipmentService
        ).getShipmentById(shipmentId);
    }


    /*
     * ============================================================
     * CREATE SHIPMENT
     * ============================================================
     */

    @Test
    void createShipment_logisticsOperator_shouldReturn201()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        orderId,
                        "Warehouse Address",
                        "Customer Address",
                        "DHL"
                );

        ShipmentResponse response =
                new ShipmentResponse(
                        shipmentId,
                        orderId,
                        "SHP-1234567890ABCDEF",
                        ShipmentStatus.CREATED,
                        "DHL",
                        "Warehouse Address",
                        "Customer Address",
                        null,
                        null,
                        null,
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                );

        when(
                shipmentService.createShipment(
                        any(CreateShipmentRequest.class)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        post("/api/v1/shipments")
                                .with(
                                        user("logistics-operator")
                                                .roles(
                                                        "LOGISTICS_OPERATOR"
                                                )
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isCreated()
                )
                .andExpect(
                        jsonPath("$.id")
                                .value(shipmentId.toString())
                )
                .andExpect(
                        jsonPath("$.orderId")
                                .value(orderId.toString())
                )
                .andExpect(
                        jsonPath("$.trackingNumber")
                                .value(
                                        "SHP-1234567890ABCDEF"
                                )
                )
                .andExpect(
                        jsonPath("$.status")
                                .value("CREATED")
                );

        verify(
                shipmentService
        ).createShipment(
                any(CreateShipmentRequest.class)
        );
    }


    @Test
    void createShipment_admin_shouldReturn201()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        orderId,
                        "Warehouse Address",
                        "Customer Address",
                        "DHL"
                );

        ShipmentResponse response =
                new ShipmentResponse(
                        shipmentId,
                        orderId,
                        "SHP-1234567890ABCDEF",
                        ShipmentStatus.CREATED,
                        "DHL",
                        "Warehouse Address",
                        "Customer Address",
                        null,
                        null,
                        null,
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                );

        when(
                shipmentService.createShipment(
                        any(CreateShipmentRequest.class)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        post("/api/v1/shipments")
                                .with(
                                        user("admin")
                                                .roles("ADMIN")
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isCreated()
                );

        verify(
                shipmentService
        ).createShipment(
                any(CreateShipmentRequest.class)
        );
    }


    @Test
    void createShipment_user_shouldReturn403()
            throws Exception {

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        UUID.randomUUID(),
                        "Warehouse Address",
                        "Customer Address",
                        "DHL"
                );

        mockMvc.perform(
                        post("/api/v1/shipments")
                                .with(
                                        user("customer")
                                                .roles("USER")
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isForbidden()
                );
    }


    /*
     * ============================================================
     * UPDATE SHIPMENT STATUS
     * ============================================================
     */

    @Test
    void updateShipmentStatus_user_shouldReturn403()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();

        UpdateShipmentStatusRequest request =
                new UpdateShipmentStatusRequest(
                        ShipmentStatus.READY_FOR_PICKUP
                );

        mockMvc.perform(
                        patch(
                                "/api/v1/shipments/{shipmentId}/status",
                                shipmentId
                        )
                                .with(
                                        user("customer")
                                                .roles("USER")
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isForbidden()
                );
    }


    @Test
    void updateShipmentStatus_logisticsOperator_shouldReturn200()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        UpdateShipmentStatusRequest request =
                new UpdateShipmentStatusRequest(
                        ShipmentStatus.READY_FOR_PICKUP
                );

        ShipmentResponse response =
                new ShipmentResponse(
                        shipmentId,
                        orderId,
                        "SHP-1234567890ABCDEF",
                        ShipmentStatus.READY_FOR_PICKUP,
                        "DHL",
                        "Warehouse Address",
                        "Customer Address",
                        null,
                        null,
                        null,
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                );

        when(
                shipmentService.updateShipmentStatus(
                        eq(shipmentId),
                        eq(ShipmentStatus.READY_FOR_PICKUP)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        patch(
                                "/api/v1/shipments/{shipmentId}/status",
                                shipmentId
                        )
                                .with(
                                        user("logistics-operator")
                                                .roles(
                                                        "LOGISTICS_OPERATOR"
                                                )
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.status")
                                .value("READY_FOR_PICKUP")
                );

        verify(
                shipmentService
        ).updateShipmentStatus(
                shipmentId,
                ShipmentStatus.READY_FOR_PICKUP
        );
    }


    @Test
    void updateShipmentStatus_admin_shouldReturn200()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        UpdateShipmentStatusRequest request =
                new UpdateShipmentStatusRequest(
                        ShipmentStatus.READY_FOR_PICKUP
                );

        ShipmentResponse response =
                new ShipmentResponse(
                        shipmentId,
                        orderId,
                        "SHP-1234567890ABCDEF",
                        ShipmentStatus.READY_FOR_PICKUP,
                        "DHL",
                        "Warehouse Address",
                        "Customer Address",
                        null,
                        null,
                        null,
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                );

        when(
                shipmentService.updateShipmentStatus(
                        eq(shipmentId),
                        eq(ShipmentStatus.READY_FOR_PICKUP)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        patch(
                                "/api/v1/shipments/{shipmentId}/status",
                                shipmentId
                        )
                                .with(
                                        user("admin")
                                                .roles("ADMIN")
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.status")
                                .value("READY_FOR_PICKUP")
                );

        verify(
                shipmentService
        ).updateShipmentStatus(
                shipmentId,
                ShipmentStatus.READY_FOR_PICKUP
        );
    }


    /*
     * ============================================================
     * GET SHIPMENT BY ORDER ID
     * ============================================================
     */

    @Test
    void getShipmentByOrderId_user_shouldReturn200()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        ShipmentResponse response =
                new ShipmentResponse(
                        shipmentId,
                        orderId,
                        "SHP-1234567890ABCDEF",
                        ShipmentStatus.IN_TRANSIT,
                        "DHL",
                        "Warehouse Address",
                        "Customer Address",
                        null,
                        null,
                        null,
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                );

        when(
                shipmentService.getShipmentByOrderId(orderId)
        ).thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/shipments/order/{orderId}",
                                orderId
                        )
                                .with(
                                        user("customer")
                                                .roles("USER")
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.orderId")
                                .value(orderId.toString())
                );

        verify(
                shipmentService
        ).getShipmentByOrderId(orderId);
    }


    /*
     * ============================================================
     * GET SHIPMENT BY TRACKING NUMBER
     * ============================================================
     */

    @Test
    void getShipmentByTrackingNumber_user_shouldReturn200()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        String trackingNumber =
                "SHP-1234567890ABCDEF";

        ShipmentResponse response =
                new ShipmentResponse(
                        shipmentId,
                        orderId,
                        trackingNumber,
                        ShipmentStatus.IN_TRANSIT,
                        "DHL",
                        "Warehouse Address",
                        "Customer Address",
                        null,
                        null,
                        null,
                        OffsetDateTime.now(),
                        OffsetDateTime.now()
                );

        when(
                shipmentService.getShipmentByTrackingNumber(
                        trackingNumber
                )
        ).thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/shipments/tracking/{trackingNumber}",
                                trackingNumber
                        )
                                .with(
                                        user("customer")
                                                .roles("USER")
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.trackingNumber")
                                .value(trackingNumber)
                )
                .andExpect(
                        jsonPath("$.status")
                                .value("IN_TRANSIT")
                );

        verify(
                shipmentService
        ).getShipmentByTrackingNumber(
                trackingNumber
        );
    }


    /*
     * ============================================================
     * GET SHIPMENT TRACKING
     * ============================================================
     */

    @Test
    void getShipmentTracking_user_shouldReturn200()
            throws Exception {

        UUID shipmentId = UUID.randomUUID();

        ShipmentTrackingResponse response =
                new ShipmentTrackingResponse(
                        shipmentId,
                        "SHP-1234567890ABCDEF",
                        List.of()
                );

        when(
                shipmentService.getShipmentTracking(shipmentId)
        ).thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/shipments/{shipmentId}/tracking",
                                shipmentId
                        )
                                .with(
                                        user("customer")
                                                .roles("USER")
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.shipmentId")
                                .value(shipmentId.toString())
                )
                .andExpect(
                        jsonPath("$.trackingNumber")
                                .value(
                                        "SHP-1234567890ABCDEF"
                                )
                )
                .andExpect(
                        jsonPath("$.events")
                                .isArray()
                );

        verify(
                shipmentService
        ).getShipmentTracking(shipmentId);
    }


    /*
     * ============================================================
     * INVALID REQUEST / AUTHORIZATION
     * ============================================================
     */

    @Test
    void createShipment_withInvalidRequest_userShouldReturn403()
            throws Exception {

        CreateShipmentRequest request =
                new CreateShipmentRequest(
                        null,
                        "",
                        "",
                        "DHL"
                );

        mockMvc.perform(
                        post("/api/v1/shipments")
                                .with(
                                        user("customer")
                                                .roles("USER")
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(
                        status().isForbidden()
                );
    }
}