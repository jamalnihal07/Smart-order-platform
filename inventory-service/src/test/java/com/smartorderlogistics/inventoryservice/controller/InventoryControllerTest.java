package com.smartorderlogistics.inventoryservice.controller;

import com.smartorderlogistics.inventoryservice.dto.request.*;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementPageResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryMovementResponse;
import com.smartorderlogistics.inventoryservice.dto.response.InventoryResponse;
import com.smartorderlogistics.inventoryservice.entity.InventoryMovementType;
import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import com.smartorderlogistics.inventoryservice.service.InventoryService;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;



import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InventoryController.class)
@AutoConfigureMockMvc(addFilters = false)
class InventoryControllerTest {

    private static final String IDEMPOTENCY_KEY = "test-idempotency-key";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private InventoryService inventoryService;

    private final UUID productId = UUID.randomUUID();

    private final UUID inventoryId = UUID.randomUUID();

    @Test
    void createInventory_shouldReturnCreatedResponse() throws Exception {

        CreateInventoryRequest request =
                new CreateInventoryRequest(
                        productId,
                        100L
                );

        InventoryResponse response =
                buildInventoryResponse(
                        100L,
                        0L,
                        InventoryStatus.ACTIVE
                );

        when(inventoryService.createInventory(any()))
                .thenReturn(response);

        mockMvc.perform(
                        post("/api/v1/inventories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productId")
                        .value(productId.toString()))
                .andExpect(jsonPath("$.totalQuantity")
                        .value(100))
                .andExpect(jsonPath("$.reservedQuantity")
                        .value(0))
                .andExpect(jsonPath("$.availableQuantity")
                        .value(100))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(inventoryService)
                .createInventory(any(CreateInventoryRequest.class));
    }

    @Test
    void getInventoryByProductId_shouldReturnOkResponse()
            throws Exception {

        InventoryResponse response =
                buildInventoryResponse(
                        100L,
                        20L,
                        InventoryStatus.ACTIVE
                );

        when(inventoryService.getInventoryByProductId(productId))
                .thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/inventories/product/{productId}",
                                productId
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId")
                        .value(productId.toString()))
                .andExpect(jsonPath("$.availableQuantity")
                        .value(80));

        verify(inventoryService)
                .getInventoryByProductId(productId);
    }

    @Test
    void getMovementHistory_shouldReturnPaginatedResponse()
            throws Exception {

        InventoryMovementResponse movement =
                buildMovementResponse(
                        50L,
                        InventoryMovementType.STOCK_ADDED
                );

        InventoryMovementPageResponse response =
                new InventoryMovementPageResponse(
                        List.of(movement),
                        1,
                        20,
                        41,
                        3,
                        false,
                        false
                );

        when(
                inventoryService.getMovementHistory(
                        productId,
                        1,
                        20
                )
        ).thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/inventories/product/{productId}/movements",
                                productId
                        )
                                .param("page", "1")
                                .param("size", "20")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()")
                        .value(1))
                .andExpect(jsonPath("$.page")
                        .value(1))
                .andExpect(jsonPath("$.size")
                        .value(20))
                .andExpect(jsonPath("$.totalElements")
                        .value(41))
                .andExpect(jsonPath("$.totalPages")
                        .value(3))
                .andExpect(jsonPath("$.first")
                        .value(false))
                .andExpect(jsonPath("$.last")
                        .value(false))
                .andExpect(jsonPath("$.content[0].quantity")
                        .value(50))
                .andExpect(jsonPath("$.content[0].movementType")
                        .value("STOCK_ADDED"));

        verify(inventoryService)
                .getMovementHistory(productId, 1, 20);
    }

    @Test
    void getMovementHistory_shouldUseDefaultPagination()
            throws Exception {

        InventoryMovementPageResponse response =
                new InventoryMovementPageResponse(
                        List.of(),
                        0,
                        20,
                        0,
                        0,
                        true,
                        true
                );

        when(
                inventoryService.getMovementHistory(
                        productId,
                        0,
                        20
                )
        ).thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/inventories/product/{productId}/movements",
                                productId
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page")
                        .value(0))
                .andExpect(jsonPath("$.size")
                        .value(20))
                .andExpect(jsonPath("$.totalElements")
                        .value(0))
                .andExpect(jsonPath("$.content")
                        .isEmpty());

        verify(inventoryService)
                .getMovementHistory(productId, 0, 20);
    }

    @Test
    void addStock_shouldReturnOkResponse() throws Exception {

        AddStockRequest request =
                new AddStockRequest(50L);

        InventoryResponse response =
                buildInventoryResponse(
                        150L,
                        20L,
                        InventoryStatus.ACTIVE
                );

        when(
                inventoryService.addStock(
                        eq(productId),
                        any(AddStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        patch(
                                "/api/v1/inventories/product/{productId}/stock",
                                productId
                        )
                                .header(
                                        "Idempotency-Key",
                                        IDEMPOTENCY_KEY
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity")
                        .value(150))
                .andExpect(jsonPath("$.availableQuantity")
                        .value(130));

        verify(inventoryService)
                .addStock(
                        eq(productId),
                        any(AddStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                );
    }

    @Test
    void reserveStock_shouldReturnOkResponse() throws Exception {

        ReserveStockRequest request =
                new ReserveStockRequest(30L);

        InventoryResponse response =
                buildInventoryResponse(
                        100L,
                        50L,
                        InventoryStatus.ACTIVE
                );

        when(
                inventoryService.reserveStock(
                        eq(productId),
                        any(ReserveStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        post(
                                "/api/v1/inventories/product/{productId}/reservations",
                                productId
                        )
                                .header(
                                        "Idempotency-Key",
                                        IDEMPOTENCY_KEY
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservedQuantity")
                        .value(50))
                .andExpect(jsonPath("$.availableQuantity")
                        .value(50));

        verify(inventoryService)
                .reserveStock(
                        eq(productId),
                        any(ReserveStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                );
    }

    @Test
    void releaseStock_shouldReturnOkResponse() throws Exception {

        ReleaseStockRequest request =
                new ReleaseStockRequest(10L);

        InventoryResponse response =
                buildInventoryResponse(
                        100L,
                        30L,
                        InventoryStatus.ACTIVE
                );

        when(
                inventoryService.releaseStock(
                        eq(productId),
                        any(ReleaseStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        post(
                                "/api/v1/inventories/product/{productId}/reservations/release",
                                productId
                        )
                                .header(
                                        "Idempotency-Key",
                                        IDEMPOTENCY_KEY
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reservedQuantity")
                        .value(30));

        verify(inventoryService)
                .releaseStock(
                        eq(productId),
                        any(ReleaseStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                );
    }

    @Test
    void consumeStock_shouldReturnOkResponse() throws Exception {

        ConsumeStockRequest request =
                new ConsumeStockRequest(20L);

        InventoryResponse response =
                buildInventoryResponse(
                        80L,
                        20L,
                        InventoryStatus.ACTIVE
                );

        when(
                inventoryService.consumeStock(
                        eq(productId),
                        any(ConsumeStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        post(
                                "/api/v1/inventories/product/{productId}/reservations/consume",
                                productId
                        )
                                .header(
                                        "Idempotency-Key",
                                        IDEMPOTENCY_KEY
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity")
                        .value(80))
                .andExpect(jsonPath("$.reservedQuantity")
                        .value(20));

        verify(inventoryService)
                .consumeStock(
                        eq(productId),
                        any(ConsumeStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                );
    }

    @Test
    void adjustStock_shouldReturnOkResponse() throws Exception {

        AdjustStockRequest request =
                new AdjustStockRequest(150L);

        InventoryResponse response =
                buildInventoryResponse(
                        150L,
                        20L,
                        InventoryStatus.ACTIVE
                );

        when(
                inventoryService.adjustStock(
                        eq(productId),
                        any(AdjustStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        post(
                                "/api/v1/inventories/product/{productId}/adjustments",
                                productId
                        )
                                .header(
                                        "Idempotency-Key",
                                        IDEMPOTENCY_KEY
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity")
                        .value(150));

        verify(inventoryService)
                .adjustStock(
                        eq(productId),
                        any(AdjustStockRequest.class),
                        eq(IDEMPOTENCY_KEY)
                );
    }

    @Test
    void updateStatus_shouldReturnOkResponse() throws Exception {

        UpdateInventoryStatusRequest request =
                new UpdateInventoryStatusRequest(
                        InventoryStatus.INACTIVE
                );

        InventoryResponse response =
                buildInventoryResponse(
                        100L,
                        20L,
                        InventoryStatus.INACTIVE
                );

        when(
                inventoryService.updateStatus(
                        eq(productId),
                        any(UpdateInventoryStatusRequest.class)
                )
        ).thenReturn(response);

        mockMvc.perform(
                        patch(
                                "/api/v1/inventories/product/{productId}/status",
                                productId
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("INACTIVE"));

        verify(inventoryService)
                .updateStatus(
                        eq(productId),
                        any(UpdateInventoryStatusRequest.class)
                );
    }

    private InventoryResponse buildInventoryResponse(
            long totalQuantity,
            long reservedQuantity,
            InventoryStatus status) {

        return new InventoryResponse(
                inventoryId,
                productId,
                totalQuantity,
                reservedQuantity,
                totalQuantity - reservedQuantity,
                status,
                0L,
                Instant.now(),
                Instant.now()
        );
    }

    private InventoryMovementResponse buildMovementResponse(
            long quantity,
            InventoryMovementType movementType) {

        return new InventoryMovementResponse(
                UUID.randomUUID(),
                inventoryId,
                movementType,
                quantity,
                0L,
                quantity,
                0L,
                movementType == InventoryMovementType.STOCK_RESERVED
                        ? quantity
                        : 0L,
                Instant.now()
        );
    }
}