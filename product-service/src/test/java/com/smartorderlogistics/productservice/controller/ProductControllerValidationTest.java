package com.smartorderlogistics.productservice.controller;

import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.config.ProductPageableValidator;
import com.smartorderlogistics.productservice.exception.DuplicateProductException;
import com.smartorderlogistics.productservice.exception.GlobalExceptionHandler;
import com.smartorderlogistics.productservice.exception.ProductNotFoundException;
import com.smartorderlogistics.productservice.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest(ProductController.class)
@Import({
        GlobalExceptionHandler.class,
        ProductPageableValidator.class
})
class ProductControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void createProduct_shouldRejectMissingRequiredFields()
            throws Exception {

        String requestBody = """
                {
                    "description": "Invalid product"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message")
                        .value("Request validation failed."))
                .andExpect(jsonPath("$.fieldErrors.sku")
                        .value("SKU is required"))
                .andExpect(jsonPath("$.fieldErrors.name")
                        .value("Product name is required"))
                .andExpect(jsonPath("$.fieldErrors.category")
                        .value("Category is required"))
                .andExpect(jsonPath("$.fieldErrors.price")
                        .value("Price is required"))
                .andExpect(jsonPath("$.fieldErrors.currency")
                        .value("Currency is required"));
    }

    @Test
    void createProduct_shouldRejectNegativePrice()
            throws Exception {

        String requestBody = """
                {
                    "sku": "LAPTOP-100",
                    "name": "Dell Laptop",
                    "category": "LAPTOPS",
                    "price": -100,
                    "currency": "INR"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.price")
                        .value("Price must not be negative"));
    }

    @Test
    void createProduct_shouldRejectInvalidCurrencyLength()
            throws Exception {

        String requestBody = """
                {
                    "sku": "LAPTOP-101",
                    "name": "Dell Laptop",
                    "category": "LAPTOPS",
                    "price": 75000,
                    "currency": "IN"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.currency")
                        .value("Currency must be exactly 3 characters"));
    }

    @Test
    void createProduct_shouldRejectMalformedJson()
            throws Exception {

        String malformedJson = """
                {
                    "sku": "LAPTOP-102",
                    "name":
                """;

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(malformedJson)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message")
                        .value("Request body is invalid or malformed."));
    }

    @Test
    void createProduct_shouldRejectInvalidCategory()
            throws Exception {

        String requestBody = """
                {
                    "sku": "LAPTOP-103",
                    "name": "Dell Laptop",
                    "category": "INVALID_CATEGORY",
                    "price": 75000,
                    "currency": "INR"
                }
                """;

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message")
                        .value("Request body is invalid or malformed."));
    }

    @Test
    void getProductById_shouldRejectInvalidUuid()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products/not-a-valid-uuid")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.message")
                        .value("Invalid value for parameter 'productId'."));
    }

    @Test
    void getProductById_shouldReturnNotFound()
            throws Exception {

        String productId =
                "11111111-1111-1111-1111-111111111111";

        when(productService.getProductById(
                any()
        )).thenThrow(
                new ProductNotFoundException(
                        "Product with ID '" +
                        productId +
                        "' not found."
                )
        );

        mockMvc.perform(
                        get("/api/v1/products/{productId}", productId)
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
    void createProduct_shouldReturnConflictForDuplicateSku()
            throws Exception {

        String requestBody = """
                {
                    "sku": "LAPTOP-104",
                    "name": "Dell Laptop",
                    "category": "LAPTOPS",
                    "price": 75000,
                    "currency": "INR"
                }
                """;

        when(productService.createProduct(any()))
                .thenThrow(
                        new DuplicateProductException(
                                "Product with SKU 'LAPTOP-104' already exists."
                        )
                );

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error")
                        .value("PRODUCT_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Product with SKU 'LAPTOP-104' already exists."
                        ));
    }
}