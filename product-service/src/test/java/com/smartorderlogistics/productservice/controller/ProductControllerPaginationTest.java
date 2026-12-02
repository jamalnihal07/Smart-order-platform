package com.smartorderlogistics.productservice.controller;

import com.smartorderlogistics.productservice.config.ProductPageableValidator;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.exception.GlobalExceptionHandler;
import com.smartorderlogistics.productservice.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({
        GlobalExceptionHandler.class,
        ProductPageableValidator.class
})
class ProductControllerPaginationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void getAllProducts_shouldUseDefaultPagination()
            throws Exception {

        ProductResponse productResponse = new ProductResponse();

        when(productService.getAllProducts(any()))
                .thenReturn(
                        new PageImpl<>(
                                List.of(productResponse),
                                PageRequest.of(
                                        0,
                                        20,
                                        Sort.by(
                                                Sort.Order.desc("createdAt"),
                                                Sort.Order.desc("id")
                                        )
                                ),
                                1
                        )
                );

        mockMvc.perform(
                        get("/api/v1/products")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.totalElements").value(1));

        verify(productService).getAllProducts(any());
    }

    @Test
    void getAllProducts_shouldAcceptValidPagination()
            throws Exception {

        when(productService.getAllProducts(any()))
                .thenReturn(
                        new PageImpl<>(
                                List.of(),
                                PageRequest.of(
                                        2,
                                        50,
                                        Sort.by(
                                                Sort.Direction.ASC,
                                                "name"
                                        )
                                ),
                                0
                        )
                );

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("page", "2")
                                .param("size", "50")
                                .param("sort", "name,asc")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.number").value(2))
                .andExpect(jsonPath("$.totalElements").value(0));

        verify(productService).getAllProducts(any());
    }

    @Test
    void getAllProducts_shouldAcceptMaximumPageSize()
            throws Exception {

        when(productService.getAllProducts(any()))
                .thenReturn(
                        new PageImpl<>(
                                List.of(),
                                PageRequest.of(0, 100),
                                0
                        )
                );

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("page", "0")
                                .param("size", "100")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));

        verify(productService).getAllProducts(any());
    }

    @Test
    void getAllProducts_shouldRejectPageSizeGreaterThan100()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("page", "0")
                                .param("size", "101")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PAGINATION"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Page size must be between 1 and 100."
                        ));

        verifyNoInteractions(productService);
    }

    @Test
    void getAllProducts_shouldRejectNegativePage()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("page", "-1")
                                .param("size", "20")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PAGINATION"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Page number must not be negative."
                        ));

        verifyNoInteractions(productService);
    }

    @Test
    void getAllProducts_shouldRejectZeroPageSize()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("page", "0")
                                .param("size", "0")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PAGINATION"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Page size must be between 1 and 100."
                        ));

        verifyNoInteractions(productService);
    }

    @Test
    void getAllProducts_shouldAcceptValidDescendingSort()
            throws Exception {

        when(productService.getAllProducts(any()))
                .thenReturn(
                        new PageImpl<>(
                                List.of(),
                                PageRequest.of(
                                        0,
                                        20,
                                        Sort.by(
                                                Sort.Direction.DESC,
                                                "price"
                                        )
                                ),
                                0
                        )
                );

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("sort", "price,desc")
                )
                .andExpect(status().isOk());

        verify(productService).getAllProducts(any());
    }

    @Test
    void getAllProducts_shouldRejectUnsupportedSortField()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/products")
                                .param("sort", "unknownField,asc")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error")
                        .value("INVALID_PAGINATION"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Sorting by field 'unknownField' is not supported."
                        ));

        verifyNoInteractions(productService);
    }
}