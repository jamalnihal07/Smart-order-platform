package com.smartorderlogistics.productservice.controller;

import com.smartorderlogistics.productservice.config.ProductPageableValidator;
import com.smartorderlogistics.productservice.dto.request.ProductStatusUpdateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.exception.GlobalExceptionHandler;
import com.smartorderlogistics.productservice.exception.ProductNotFoundException;
import com.smartorderlogistics.productservice.service.ProductService;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerStatusTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ProductPageableValidator productPageableValidator;

    private UUID productId;

    @BeforeEach
    void setUp() {

        productId = UUID.randomUUID();
    }

    @Test
    void updateProductStatus_shouldReturnOk() throws Exception {

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.INACTIVE);
        request.setVersion(0L);

        ProductResponse response =
                new ProductResponse();

        response.setId(productId);
        response.setSku("LAPTOP-001");
        response.setName("Business Laptop");
        response.setStatus(ProductStatus.INACTIVE);
        response.setVersion(1L);

        when(productService.updateProductStatus(
                eq(productId),
                any(ProductStatusUpdateRequest.class)
        )).thenReturn(response);

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                productId
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.id")
                                .value(productId.toString())
                )
                .andExpect(
                        jsonPath("$.sku")
                                .value("LAPTOP-001")
                )
                .andExpect(
                        jsonPath("$.status")
                                .value("INACTIVE")
                );
    }

    @Test
    void updateProductStatus_shouldActivateProduct()
            throws Exception {

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.ACTIVE);
        request.setVersion(0L);

        ProductResponse response =
                new ProductResponse();

        response.setId(productId);
        response.setSku("LAPTOP-001");
        response.setName("Business Laptop");
        response.setStatus(ProductStatus.ACTIVE);
        response.setVersion(1L);

        when(productService.updateProductStatus(
                eq(productId),
                any(ProductStatusUpdateRequest.class)
        )).thenReturn(response);

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                productId
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.status")
                                .value("ACTIVE")
                );
    }

    @Test
    void updateProductStatus_shouldReturnBadRequestWhenStatusMissing()
            throws Exception {

        String requestBody = """
                {
                    "version": 0
                }
                """;

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                productId
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("VALIDATION_FAILED")
                )
                .andExpect(
                        jsonPath("$.fieldErrors.status")
                                .value("Product status is required")
                );
    }

    @Test
    void updateProductStatus_shouldReturnBadRequestForInvalidStatus()
            throws Exception {

        String requestBody = """
                {
                    "status": "DELETED",
                    "version": 0
                }
                """;

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                productId
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("MALFORMED_REQUEST")
                );
    }

    @Test
    void updateProductStatus_shouldReturnBadRequestForInvalidUuid()
            throws Exception {

        String requestBody = """
                {
                    "status": "INACTIVE",
                    "version": 0
                }
                """;

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                "invalid-uuid"
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("INVALID_PARAMETER")
                );
    }

    @Test
    void updateProductStatus_shouldReturnBadRequestForMalformedJson()
            throws Exception {

        String requestBody = """
                {
                    "status":
                """;

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                productId
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("MALFORMED_REQUEST")
                );
    }

    @Test
    void updateProductStatus_shouldReturnNotFound()
            throws Exception {

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.INACTIVE);
        request.setVersion(0L);

        when(productService.updateProductStatus(
                eq(productId),
                any(ProductStatusUpdateRequest.class)
        )).thenThrow(
                new ProductNotFoundException(
                        "Product with ID '" +
                        productId +
                        "' not found."
                )
        );

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                productId
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request
                                        )
                                )
                )
                .andExpect(status().isNotFound())
                .andExpect(
                        jsonPath("$.error")
                                .value("PRODUCT_NOT_FOUND")
                );
    }
}