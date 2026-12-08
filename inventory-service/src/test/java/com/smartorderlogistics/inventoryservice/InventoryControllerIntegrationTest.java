package com.smartorderlogistics.inventoryservice;



import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

import com.smartorderlogistics.inventoryservice.dto.request.CreateInventoryRequest;
import com.smartorderlogistics.inventoryservice.dto.request.UpdateInventoryStatusRequest;
import com.smartorderlogistics.inventoryservice.entity.InventoryStatus;
import com.smartorderlogistics.inventoryservice.repository.InventoryMovementRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryOperationRepository;
import com.smartorderlogistics.inventoryservice.repository.InventoryRepository;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@Testcontainers(disabledWithoutDocker = true)
@ActiveProfiles("test")
class InventoryControllerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    private InventoryOperationRepository inventoryOperationRepository;

    @Test
    void createInventory_shouldReturnCreatedResponse() throws Exception {

        UUID productId = UUID.randomUUID();

        CreateInventoryRequest request =
                new CreateInventoryRequest(
                        productId,
                        100L
                );

        mockMvc.perform(
                        post("/api/v1/inventories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.productId").value(productId.toString()))
                .andExpect(jsonPath("$.totalQuantity").value(100))
                .andExpect(jsonPath("$.reservedQuantity").value(0))
                .andExpect(jsonPath("$.availableQuantity").value(100))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void getInventoryByProductId_shouldReturnInventory() throws Exception {

        UUID productId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/v1/inventories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                new CreateInventoryRequest(
                                                        productId,
                                                        50L
                                                )
                                        )
                                )
                )
                .andExpect(status().isCreated());

        mockMvc.perform(
                        get("/api/v1/inventories/product/{productId}", productId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productId").value(productId.toString()))
                .andExpect(jsonPath("$.totalQuantity").value(50))
                .andExpect(jsonPath("$.reservedQuantity").value(0))
                .andExpect(jsonPath("$.availableQuantity").value(50));
    }

    @Test
    void getInventoryByProductId_whenInventoryDoesNotExist_shouldReturnNotFound()
            throws Exception {

        UUID productId = UUID.randomUUID();

        mockMvc.perform(
                        get("/api/v1/inventories/product/{productId}", productId)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path")
                        .value("/api/v1/inventories/product/" + productId));
    }

    @Test
    void createInventory_whenDuplicateProduct_shouldReturnConflict()
            throws Exception {

        UUID productId = UUID.randomUUID();

        CreateInventoryRequest request =
                new CreateInventoryRequest(
                        productId,
                        100L
                );

        mockMvc.perform(
                        post("/api/v1/inventories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated());

        mockMvc.perform(
                        post("/api/v1/inventories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void createInventory_withNegativeQuantity_shouldReturnBadRequest()
            throws Exception {

        UUID productId = UUID.randomUUID();

        CreateInventoryRequest request =
                new CreateInventoryRequest(
                        productId,
                        -1L
                );

        mockMvc.perform(
                        post("/api/v1/inventories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value(containsString("Total quantity cannot be negative")));
    }

    @Test
    void createInventory_withMissingProductId_shouldReturnBadRequest()
            throws Exception {

        String requestBody = """
                {
                    "totalQuantity": 100
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value(containsString("Product ID is required")));
    }

    @Test
    void addStock_shouldReturnUpdatedInventory() throws Exception {

        UUID productId = createInventory(100L);

        String requestBody = """
                {
                    "quantity": 50
                }
                """;

        mockMvc.perform(
                        patch("/api/v1/inventories/product/{productId}/stock",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        "controller-add-stock-1"
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(150))
                .andExpect(jsonPath("$.reservedQuantity").value(0))
                .andExpect(jsonPath("$.availableQuantity").value(150));
    }

    @Test
    void reserveStock_shouldReturnUpdatedInventory() throws Exception {

        UUID productId = createInventory(100L);

        String requestBody = """
                {
                    "quantity": 40
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        "controller-reserve-stock-1"
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(100))
                .andExpect(jsonPath("$.reservedQuantity").value(40))
                .andExpect(jsonPath("$.availableQuantity").value(60));
    }

    @Test
    void reserveStock_whenInsufficientStock_shouldReturnConflict()
            throws Exception {

        UUID productId = createInventory(10L);

        String requestBody = """
                {
                    "quantity": 20
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        "controller-insufficient-stock-1"
                                )
                                .content(requestBody)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value(containsString("Insufficient stock")));
    }

    @Test
    void releaseStock_shouldReturnUpdatedInventory() throws Exception {

        UUID productId = createInventory(100L);

        reserveStock(productId, 40L, "controller-release-reserve-1");

        String requestBody = """
                {
                    "quantity": 15
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations/release",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        "controller-release-stock-1"
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(100))
                .andExpect(jsonPath("$.reservedQuantity").value(25))
                .andExpect(jsonPath("$.availableQuantity").value(75));
    }

    @Test
    void consumeStock_shouldReturnUpdatedInventory() throws Exception {

        UUID productId = createInventory(100L);

        reserveStock(productId, 40L, "controller-consume-reserve-1");

        String requestBody = """
                {
                    "quantity": 25
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations/consume",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        "controller-consume-stock-1"
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(75))
                .andExpect(jsonPath("$.reservedQuantity").value(15))
                .andExpect(jsonPath("$.availableQuantity").value(60));
    }

    @Test
    void adjustStock_shouldReturnUpdatedInventory() throws Exception {

        UUID productId = createInventory(100L);

        reserveStock(productId, 30L, "controller-adjust-reserve-1");

        String requestBody = """
                {
                    "totalQuantity": 120
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/adjustments",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        "controller-adjust-stock-1"
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(120))
                .andExpect(jsonPath("$.reservedQuantity").value(30))
                .andExpect(jsonPath("$.availableQuantity").value(90));
    }

    @Test
    void updateStatus_shouldReturnUpdatedInventory() throws Exception {

        UUID productId = createInventory(100L);

        UpdateInventoryStatusRequest request =
                new UpdateInventoryStatusRequest(
                        InventoryStatus.INACTIVE
                );

        mockMvc.perform(
                        patch("/api/v1/inventories/product/{productId}/status",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void movementHistory_shouldReturnPaginatedResponse() throws Exception {

        UUID productId = createInventory(100L);

        addStock(productId, 20L, "controller-history-add-1");
        reserveStock(productId, 30L, "controller-history-reserve-1");
        releaseStock(productId, 10L, "controller-history-release-1");

        mockMvc.perform(
                        get(
                                "/api/v1/inventories/product/{productId}/movements",
                                productId
                        )
                                .param("page", "0")
                                .param("size", "2")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));
    }

    @Test
    void movementHistory_withInvalidPage_shouldReturnBadRequest()
            throws Exception {

        UUID productId = createInventory(100L);

        mockMvc.perform(
                        get(
                                "/api/v1/inventories/product/{productId}/movements",
                                productId
                        )
                                .param("page", "-1")
                                .param("size", "20")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void movementHistory_withInvalidSize_shouldReturnBadRequest()
            throws Exception {

        UUID productId = createInventory(100L);

        mockMvc.perform(
                        get(
                                "/api/v1/inventories/product/{productId}/movements",
                                productId
                        )
                                .param("page", "0")
                                .param("size", "101")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void reserveStock_withoutIdempotencyKey_shouldReturnBadRequest()
            throws Exception {

        UUID productId = createInventory(100L);

        String requestBody = """
                {
                    "quantity": 10
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void reserveStock_withBlankIdempotencyKey_shouldReturnBadRequest()
            throws Exception {

        UUID productId = createInventory(100L);

        String requestBody = """
                {
                    "quantity": 10
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        "   "
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void reserveStock_withZeroQuantity_shouldReturnBadRequest()
            throws Exception {

        UUID productId = createInventory(100L);

        String requestBody = """
                {
                    "quantity": 0
                }
                """;

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        "controller-zero-quantity-1"
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private UUID createInventory(long quantity)
            throws Exception {

        UUID productId = UUID.randomUUID();

        CreateInventoryRequest request =
                new CreateInventoryRequest(
                        productId,
                        quantity
                );

        mockMvc.perform(
                        post("/api/v1/inventories")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated());

        return productId;
    }

    private void reserveStock(
            UUID productId,
            long quantity,
            String idempotencyKey)
            throws Exception {

        String requestBody = """
                {
                    "quantity": %d
                }
                """.formatted(quantity);

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        idempotencyKey
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk());
    }

    private void addStock(
            UUID productId,
            long quantity,
            String idempotencyKey)
            throws Exception {

        String requestBody = """
                {
                    "quantity": %d
                }
                """.formatted(quantity);

        mockMvc.perform(
                        patch("/api/v1/inventories/product/{productId}/stock",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        idempotencyKey
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk());
    }

    private void releaseStock(
            UUID productId,
            long quantity,
            String idempotencyKey)
            throws Exception {

        String requestBody = """
                {
                    "quantity": %d
                }
                """.formatted(quantity);

        mockMvc.perform(
                        post("/api/v1/inventories/product/{productId}/reservations/release",
                                productId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .header(
                                        "Idempotency-Key",
                                        idempotencyKey
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk());
    }
}