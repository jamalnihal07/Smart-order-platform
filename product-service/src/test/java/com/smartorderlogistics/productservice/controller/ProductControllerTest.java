package com.smartorderlogistics.productservice.controller;

import com.smartorderlogistics.productservice.config.ProductPageableValidator;
import com.smartorderlogistics.productservice.dto.request.ProductCreateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductStatusUpdateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductUpdateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.exception.DuplicateProductException;
import com.smartorderlogistics.productservice.exception.InvalidPaginationException;
import com.smartorderlogistics.productservice.exception.ProductNotFoundException;
import com.smartorderlogistics.productservice.exception.ProductVersionConflictException;
import com.smartorderlogistics.productservice.service.ProductService;
import jakarta.validation.Valid;
import tools.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Pageable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ProductPageableValidator productPageableValidator;

    @Test
    void createProduct_shouldReturnCreatedResponse() throws Exception {

        UUID productId = UUID.randomUUID();

        ProductCreateRequest request =
                createProductCreateRequest();

        ProductResponse response =
                createProductResponse(productId);

        when(productService.createProduct(
                any(ProductCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        endsWith("/api/v1/products/" + productId)
                ))
                .andExpect(jsonPath("$.id")
                        .value(productId.toString()))
                .andExpect(jsonPath("$.sku")
                        .value("LAPTOP-001"))
                .andExpect(jsonPath("$.name")
                        .value("Dell Laptop"))
                .andExpect(jsonPath("$.category")
                        .value("LAPTOPS"))
                .andExpect(jsonPath("$.price")
                        .value(75000.00))
                .andExpect(jsonPath("$.currency")
                        .value("INR"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"))
                .andExpect(jsonPath("$.version")
                        .value(0));

        verify(productService)
                .createProduct(
                        any(ProductCreateRequest.class));
    }

    @Test
    void createProduct_shouldReturnBadRequestWhenValidationFails()
            throws Exception {

        ProductCreateRequest request =
                new ProductCreateRequest();

        request.setSku("");
        request.setName("");
        request.setDescription("Test laptop");
        request.setCategory(ProductCategory.LAPTOPS);
        request.setPrice(new BigDecimal("-100"));
        request.setCurrency("IN");

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.sku")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.name")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.price")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.currency")
                        .exists());

        verify(productService, never())
                .createProduct(
                        any(ProductCreateRequest.class));
    }

    @Test
    void createProduct_shouldReturnConflictWhenSkuAlreadyExists()
            throws Exception {

        ProductCreateRequest request =
                createProductCreateRequest();

        when(productService.createProduct(
                any(ProductCreateRequest.class)))
                .thenThrow(
                        new DuplicateProductException(
                                "Product with SKU 'LAPTOP-001' already exists."
                        )
                );

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status")
                        .value(409))
                .andExpect(jsonPath("$.error")
                        .value("PRODUCT_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Product with SKU 'LAPTOP-001' already exists."
                        ));
    }

    @Test
    void createProduct_shouldReturnBadRequestForMalformedJson()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content("{invalid-json}")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.error")
                        .value("MALFORMED_REQUEST"));

        verify(productService, never())
                .createProduct(
                        any(ProductCreateRequest.class));
    }

    @Test
    void createProduct_shouldReturnInternalServerErrorForUnexpectedException()
            throws Exception {

        ProductCreateRequest request =
                createProductCreateRequest();

        when(productService.createProduct(
                any(ProductCreateRequest.class)))
                .thenThrow(
                        new RuntimeException(
                                "Sensitive internal database information"
                        )
                );

        mockMvc.perform(
                        post("/api/v1/products")
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status")
                        .value(500))
                .andExpect(jsonPath("$.error")
                        .value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "An unexpected error occurred. Please try again later."
                        ))
                .andExpect(jsonPath("$.message")
                        .value(org.hamcrest.Matchers.not(
                                org.hamcrest.Matchers.containsString(
                                        "Sensitive internal database information"
                                )
                        )))
                .andExpect(jsonPath("$.path")
                        .value("/api/v1/products"));
    }

    @Test
    void getProductById_shouldReturnProduct()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductResponse response =
                createProductResponse(productId);

        when(productService.getProductById(productId))
                .thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/products/{productId}",
                                productId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(productId.toString()))
                .andExpect(jsonPath("$.sku")
                        .value("LAPTOP-001"))
                .andExpect(jsonPath("$.name")
                        .value("Dell Laptop"));

        verify(productService)
                .getProductById(productId);
    }

    @Test
    void getProductById_shouldReturnNotFound()
            throws Exception {

        UUID productId = UUID.randomUUID();

        when(productService.getProductById(productId))
                .thenThrow(
                        new ProductNotFoundException(
                                "Product with ID '" +
                                productId +
                                "' not found."
                        )
                );

        mockMvc.perform(
                        get("/api/v1/products/{productId}",
                                productId)
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404))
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
    void getProductById_shouldReturnBadRequestForInvalidUuid()
            throws Exception {

        mockMvc.perform(
                        get(
                                "/api/v1/products/{productId}",
                                "invalid-uuid")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PARAMETER"));

        verify(productService, never())
                .getProductById(any(UUID.class));
    }

    @Test
    void getProductBySku_shouldReturnProduct()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductResponse response =
                createProductResponse(productId);

        when(productService.getProductBySku("LAPTOP-001"))
                .thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/products/sku/{sku}",
                                "LAPTOP-001")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku")
                        .value("LAPTOP-001"))
                .andExpect(jsonPath("$.name")
                        .value("Dell Laptop"));

        verify(productService)
                .getProductBySku("LAPTOP-001");
    }

    @Test
    void getProductBySku_shouldReturnNotFound()
            throws Exception {

        when(productService.getProductBySku("LAPTOP-999"))
                .thenThrow(
                        new ProductNotFoundException(
                                "Product with SKU 'LAPTOP-999' not found."
                        )
                );

        mockMvc.perform(
                        get(
                                "/api/v1/products/sku/{sku}",
                                "LAPTOP-999")
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status")
                        .value(404))
                .andExpect(jsonPath("$.error")
                        .value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void getAllProducts_shouldReturnProducts()
            throws Exception {

        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();

        ProductResponse first =
                createProductResponse(firstId);

        ProductResponse second =
                createProductResponse(secondId);

        Page<ProductResponse> page =
                new PageImpl<>(
                        List.of(first, second),
                        PageRequest.of(
                                0,
                                20,
                                Sort.by(
                                        Sort.Direction.DESC,
                                        "createdAt",
                                        "id"
                                )
                        ),
                        2
                );

        when(productService.getAllProducts(any()))
                .thenReturn(page);

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("page", "0")
                                .param("size", "20")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()")
                        .value(2))
                .andExpect(jsonPath("$.totalElements")
                        .value(2));

        verify(productPageableValidator)
                .validate(any(), any(), any());
        verify(productService)
                .getAllProducts(any());
    }

    @Test
    void getAllProducts_shouldReturnBadRequestForInvalidPagination()
            throws Exception {

        doThrow(
                new InvalidPaginationException(
                        "Page size must be between 1 and 100."
                )
        )
                .when(productPageableValidator)
                .validate(
                        any(Pageable.class),
                any(),
                        anyInt()
                );

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("page", "0")
                                .param("size", "101")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PAGINATION"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Page size must be between 1 and 100."
                        ));

        verify(productService, never())
                .getAllProducts(any());
    }

    @Test
    void searchProducts_shouldReturnFilteredProducts()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductResponse response =
                createProductResponse(productId);

        Page<ProductResponse> page =
                new PageImpl<>(
                        List.of(response),
                        PageRequest.of(0, 20),
                        1
                );

        when(productService.searchProducts(
                eq("laptop"),
                eq("LAPTOP-001"),
                eq(ProductCategory.LAPTOPS),
                eq(ProductStatus.ACTIVE),
                any()
        )).thenReturn(page);

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param("name", "laptop")
                                .param("sku", "LAPTOP-001")
                                .param("category", "LAPTOPS")
                                .param("status", "ACTIVE")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()")
                        .value(1))
                .andExpect(jsonPath("$.content[0].sku")
                        .value("LAPTOP-001"))
                .andExpect(jsonPath("$.totalElements")
                        .value(1));

        verify(productPageableValidator)
                .validate(any(), any(), any());

        verify(productService)
                .searchProducts(
                        eq("laptop"),
                        eq("LAPTOP-001"),
                        eq(ProductCategory.LAPTOPS),
                        eq(ProductStatus.ACTIVE),
                        any()
                );
    }

    @Test
    void searchProducts_shouldReturnBadRequestForInvalidCategory()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param(
                                        "category",
                                        "INVALID_CATEGORY")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PARAMETER"));

        verify(productService, never())
                .searchProducts(
                        any(),
                        any(),
                        any(),
                        any(),
                        any()
                );
    }

    @Test
    void searchProducts_shouldReturnBadRequestForInvalidPagination()
            throws Exception {

        doThrow(
        new InvalidPaginationException(
                "Page size must be between 1 and 100."
        )
)
        .when(productPageableValidator)
        .validate(
                any(Pageable.class),
        any(),
                anyInt()
        );

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param("size", "101")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PAGINATION"));

        verify(productService, never())
                .searchProducts(
                        any(),
                        any(),
                        any(),
                        any(),
                        any()
                );
    }

    @Test
    void updateProduct_shouldReturnUpdatedProduct()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductUpdateRequest request =
                createProductUpdateRequest();

        ProductResponse response =
                createProductResponse(productId);

        response.setName("Updated Dell Laptop");
        response.setVersion(1L);

        when(productService.updateProduct(
                eq(productId),
                any(ProductUpdateRequest.class)
        )).thenReturn(response);

        mockMvc.perform(
                        put(
                                "/api/v1/products/{productId}",
                                productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(productId.toString()))
                .andExpect(jsonPath("$.name")
                        .value("Updated Dell Laptop"))
                .andExpect(jsonPath("$.version")
                        .value(1));

        verify(productService)
                .updateProduct(
                        eq(productId),
                        any(ProductUpdateRequest.class)
                );
    }

    @Test
    void updateProduct_shouldReturnBadRequestWhenValidationFails()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductUpdateRequest request =
                new ProductUpdateRequest();

        request.setName("");
        request.setCategory(null);
        request.setPrice(new BigDecimal("-1"));
        request.setCurrency("IN");
        request.setVersion(null);

        mockMvc.perform(
                        put(
                                "/api/v1/products/{productId}",
                                productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"));

        verify(productService, never())
                .updateProduct(
                        any(UUID.class),
                        any(ProductUpdateRequest.class)
                );
    }

    @Test
    void updateProduct_shouldReturnConflictForVersionMismatch()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductUpdateRequest request =
                createProductUpdateRequest();

        when(productService.updateProduct(
                eq(productId),
                any(ProductUpdateRequest.class)
        )).thenThrow(
                new ProductVersionConflictException(
                        "Product has been modified by another request. " +
                        "Expected version 0 but current version is 1."
                )
        );

        mockMvc.perform(
                        put(
                                "/api/v1/products/{productId}",
                                productId)
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status")
                        .value(409))
                .andExpect(jsonPath("$.error")
                        .value(
                                "PRODUCT_MODIFICATION_CONFLICT"
                        ));
    }

    @Test
    void updateProductStatus_shouldReturnUpdatedProduct()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductStatusUpdateRequest request =
                createStatusUpdateRequest();

        ProductResponse response =
                createProductResponse(productId);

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
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("INACTIVE"))
                .andExpect(jsonPath("$.version")
                        .value(1));

        verify(productService)
                .updateProductStatus(
                        eq(productId),
                        any(ProductStatusUpdateRequest.class)
                );
    }

    @Test
    void updateProductStatus_shouldReturnBadRequestWhenValidationFails()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();

        request.setStatus(null);
        request.setVersion(null);

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                productId
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400))
                .andExpect(jsonPath("$.error")
                        .value("VALIDATION_FAILED"));

        verify(productService, never())
                .updateProductStatus(
                        any(UUID.class),
                        any(ProductStatusUpdateRequest.class)
                );
    }

    @Test
    void updateProductStatus_shouldReturnConflictForVersionMismatch()
            throws Exception {

        UUID productId = UUID.randomUUID();

        ProductStatusUpdateRequest request =
                createStatusUpdateRequest();

        when(productService.updateProductStatus(
                eq(productId),
                any(ProductStatusUpdateRequest.class)
        )).thenThrow(
                new ProductVersionConflictException(
                        "Product has been modified by another request. " +
                        "Expected version 0 but current version is 1."
                )
        );

        mockMvc.perform(
                        patch(
                                "/api/v1/products/{productId}/status",
                                productId
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                request))
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status")
                        .value(409))
                .andExpect(jsonPath("$.error")
                        .value(
                                "PRODUCT_MODIFICATION_CONFLICT"
                        ));
    }

    private ProductCreateRequest createProductCreateRequest() {

        ProductCreateRequest request =
                new ProductCreateRequest();

        request.setSku("LAPTOP-001");
        request.setName("Dell Laptop");
        request.setDescription("Dell business laptop");
        request.setCategory(ProductCategory.LAPTOPS);
        request.setPrice(new BigDecimal("75000.00"));
        request.setCurrency("INR");

        return request;
    }

    private ProductUpdateRequest createProductUpdateRequest() {

        ProductUpdateRequest request =
                new ProductUpdateRequest();

        request.setName("Updated Dell Laptop");
        request.setDescription("Updated description");
        request.setCategory(ProductCategory.LAPTOPS);
        request.setPrice(new BigDecimal("76000.00"));
        request.setCurrency("INR");
        request.setVersion(0L);

        return request;
    }

    private ProductStatusUpdateRequest createStatusUpdateRequest() {

        ProductStatusUpdateRequest request =
                new ProductStatusUpdateRequest();

        request.setStatus(ProductStatus.INACTIVE);
        request.setVersion(0L);

        return request;
    }

    private ProductResponse createProductResponse(
            UUID productId) {

        ProductResponse response =
                new ProductResponse();

        response.setId(productId);
        response.setSku("LAPTOP-001");
        response.setName("Dell Laptop");
        response.setDescription("Dell business laptop");
        response.setCategory(ProductCategory.LAPTOPS);
        response.setPrice(new BigDecimal("75000.00"));
        response.setCurrency("INR");
        response.setStatus(ProductStatus.ACTIVE);
        response.setCreatedAt(OffsetDateTime.now());
        response.setUpdatedAt(OffsetDateTime.now());
        response.setVersion(0L);

        return response;
    }
}