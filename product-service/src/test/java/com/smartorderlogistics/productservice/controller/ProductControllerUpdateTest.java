package com.smartorderlogistics.productservice.controller;

import com.smartorderlogistics.productservice.config.ProductPageableValidator;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.exception.DuplicateProductException;
import com.smartorderlogistics.productservice.exception.GlobalExceptionHandler;
import com.smartorderlogistics.productservice.exception.ProductNotFoundException;
import com.smartorderlogistics.productservice.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({
        GlobalExceptionHandler.class,
        ProductPageableValidator.class
})
class ProductControllerUpdateTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void updateProduct_shouldReturnUpdatedProduct()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        ProductResponse response =
                createProductResponse(productId);

        when(productService.updateProduct(
                eq(UUID.fromString(productId)),
                any()
        )).thenReturn(response);

        String requestBody = """
                {
                    "name": "Dell Latitude 5550",
                    "description": "Updated business laptop",
                    "category": "LAPTOPS",
                    "price": 85000.00,
                    "currency": "INR",
                    "version": 0
                }
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(productId))
                .andExpect(jsonPath("$.sku")
                        .value("LAPTOP-001"))
                .andExpect(jsonPath("$.name")
                        .value("Dell Latitude 5550"))
                .andExpect(jsonPath("$.description")
                        .value("Updated business laptop"))
                .andExpect(jsonPath("$.category")
                        .value("LAPTOPS"))
                .andExpect(jsonPath("$.price")
                        .value(85000.00))
                .andExpect(jsonPath("$.currency")
                        .value("INR"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));

        verify(productService)
                .updateProduct(
                        eq(UUID.fromString(productId)),
                        any()
                );
    }

    @Test
    void updateProduct_shouldRejectMissingName()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        String requestBody = """
                {
                    "description": "Updated description",
                    "category": "LAPTOPS",
                    "price": 85000.00,
                    "currency": "INR",
                    "version": 0
                }
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.name")
                        .value("Product name is required"));

        verifyNoInteractions(productService);
    }

    @Test
    void updateProduct_shouldRejectMissingCategory()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        String requestBody = """
                {
                    "name": "Updated Product",
                    "description": "Updated description",
                    "price": 85000.00,
                    "currency": "INR"
                }
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.category")
                        .value("Category is required"));

        verifyNoInteractions(productService);
    }

    @Test
    void updateProduct_shouldRejectMissingPrice()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        String requestBody = """
                {
                    "name": "Updated Product",
                    "description": "Updated description",
                    "category": "LAPTOPS",
                    "currency": "INR"
                }
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.price")
                        .value("Price is required"));

        verifyNoInteractions(productService);
    }

    @Test
    void updateProduct_shouldRejectNegativePrice()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        String requestBody = """
                {
                    "name": "Updated Product",
                    "description": "Updated description",
                    "category": "LAPTOPS",
                    "price": -1,
                    "currency": "INR"
                }
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.price")
                        .value("Price must not be negative"));

        verifyNoInteractions(productService);
    }

    @Test
    void updateProduct_shouldRejectInvalidCurrency()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        String requestBody = """
                {
                    "name": "Updated Product",
                    "description": "Updated description",
                    "category": "LAPTOPS",
                    "price": 85000.00,
                    "currency": "IN"
                }
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.currency")
                        .value(
                                "Currency must be exactly 3 characters"
                        ));

        verifyNoInteractions(productService);
    }

    @Test
    void updateProduct_shouldRejectInvalidUuid()
            throws Exception {

        String requestBody = """
                {
                    "name": "Updated Product",
                    "description": "Updated description",
                    "category": "LAPTOPS",
                    "price": 85000.00,
                    "currency": "INR",
                    "version": 0
                }
                """;

        mockMvc.perform(
                        put(
                                "/api/v1/products/{productId}",
                                "not-a-valid-uuid"
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Invalid value for parameter 'productId'."
                        ));

        verifyNoInteractions(productService);
    }

    @Test
    void updateProduct_shouldReturnNotFound()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        when(productService.updateProduct(
                eq(UUID.fromString(productId)),
                any()
        )).thenThrow(
                new ProductNotFoundException(
                        "Product with ID '" +
                        productId +
                        "' not found."
                )
        );

        String requestBody = """
                {
                    "name": "Updated Product",
                    "description": "Updated description",
                    "category": "LAPTOPS",
                    "price": 85000.00,
                    "currency": "INR",
                    "version": 0
                }
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error")
                        .value("PRODUCT_NOT_FOUND"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Product with ID '" +
                                productId +
                                "' not found."
                        ));
    }

    @Test
    void updateProduct_shouldRejectMalformedJson()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        String malformedJson = """
                {
                    "name":
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(malformedJson)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Request body is invalid or malformed."
                        ));

        verifyNoInteractions(productService);
    }

    @Test
    void updateProduct_shouldRejectInvalidCategory()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        String requestBody = """
                {
                    "name": "Updated Product",
                    "description": "Updated description",
                    "category": "INVALID_CATEGORY",
                    "price": 85000.00,
                    "currency": "INR"
                }
                """;

        mockMvc.perform(
                        put("/api/v1/products/{productId}", productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("MALFORMED_REQUEST"));

        verifyNoInteractions(productService);
    }

    private ProductResponse createProductResponse(
            String productId) {

        ProductResponse response =
                new ProductResponse();

        response.setId(
                UUID.fromString(productId)
        );

        response.setSku("LAPTOP-001");
        response.setName("Dell Latitude 5550");
        response.setDescription("Updated business laptop");
        response.setCategory(ProductCategory.LAPTOPS);
        response.setPrice(new BigDecimal("85000.00"));
        response.setCurrency("INR");
        response.setStatus(ProductStatus.ACTIVE);

        return response;
    }
}