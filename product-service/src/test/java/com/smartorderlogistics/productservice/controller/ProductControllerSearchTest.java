package com.smartorderlogistics.productservice.controller;


import com.smartorderlogistics.productservice.config.ProductPageableValidator;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.exception.GlobalExceptionHandler;
import com.smartorderlogistics.productservice.service.ProductService;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerSearchTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private ProductPageableValidator productPageableValidator;

    @Test
    void searchProducts_shouldSearchByName()
            throws Exception {

        ProductResponse response =
                new ProductResponse();

        response.setName("Gaming Laptop");

        Page<ProductResponse> page =
                new PageImpl<>(
                        List.of(response),
                        PageRequest.of(0, 20),
                        1
                );

        when(productService.searchProducts(
                eq("laptop"),
                eq(null),
                eq(null),
                eq(null),
                any()
        )).thenReturn(page);

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param("name", "laptop")
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.content[0].name")
                                .value("Gaming Laptop")
                )
                .andExpect(
                        jsonPath("$.totalElements")
                                .value(1)
                );
    }

    @Test
    void searchProducts_shouldSearchBySku()
            throws Exception {

        Page<ProductResponse> page =
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(0, 20),
                        0
                );

        when(productService.searchProducts(
                eq(null),
                eq("LAPTOP-001"),
                eq(null),
                eq(null),
                any()
        )).thenReturn(page);

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param(
                                        "sku",
                                        "LAPTOP-001"
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.totalElements")
                                .value(0)
                );
    }

    @Test
    void searchProducts_shouldFilterByCategory()
            throws Exception {

        Page<ProductResponse> page =
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(0, 20),
                        0
                );

        when(productService.searchProducts(
                eq(null),
                eq(null),
                eq(ProductCategory.LAPTOPS),
                eq(null),
                any()
        )).thenReturn(page);

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param(
                                        "category",
                                        "LAPTOPS"
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.totalElements")
                                .value(0)
                );
    }

    @Test
    void searchProducts_shouldFilterByStatus()
            throws Exception {

        Page<ProductResponse> page =
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(0, 20),
                        0
                );

        when(productService.searchProducts(
                eq(null),
                eq(null),
                eq(null),
                eq(ProductStatus.ACTIVE),
                any()
        )).thenReturn(page);

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param(
                                        "status",
                                        "ACTIVE"
                                )
                )
                .andExpect(status().isOk());
    }

    @Test
    void searchProducts_shouldSupportCombinedFilters()
            throws Exception {

        Page<ProductResponse> page =
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(0, 20),
                        0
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
                                .param(
                                        "category",
                                        "LAPTOPS"
                                )
                                .param(
                                        "status",
                                        "ACTIVE"
                                )
                )
                .andExpect(status().isOk());
    }

    @Test
    void searchProducts_shouldSupportPaginationAndSorting()
            throws Exception {

        Page<ProductResponse> page =
                new PageImpl<>(
                        List.of(),
                        PageRequest.of(1, 10),
                        0
                );

        when(productService.searchProducts(
                eq("laptop"),
                eq(null),
                eq(null),
                eq(ProductStatus.ACTIVE),
                any()
        )).thenReturn(page);

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param("name", "laptop")
                                .param("status", "ACTIVE")
                                .param("page", "1")
                                .param("size", "10")
                                .param(
                                        "sort",
                                        "price,asc"
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.number")
                                .value(1)
                )
                .andExpect(
                        jsonPath("$.size")
                                .value(10)
                );
    }

    @Test
    void searchProducts_shouldRejectInvalidCategory()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param(
                                        "category",
                                        "INVALID_CATEGORY"
                                )
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("INVALID_PARAMETER")
                );
    }

    @Test
    void searchProducts_shouldRejectInvalidStatus()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param(
                                        "status",
                                        "DELETED"
                                )
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("INVALID_PARAMETER")
                );
    }

    @Test
    void searchProducts_shouldRejectPageSizeAboveMaximum()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param("size", "101")
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("INVALID_PAGINATION")
                );
    }

    @Test
    void searchProducts_shouldRejectNegativePage()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param("page", "-1")
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("INVALID_PAGINATION")
                );
    }

    @Test
    void searchProducts_shouldRejectUnsupportedSortField()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products/search")
                                .param(
                                        "sort",
                                        "password,asc"
                                )
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error")
                                .value("INVALID_PAGINATION")
                );
    }
}