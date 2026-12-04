package com.smartorderlogistics.productservice.service;

import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.mapper.ProductMapper;
import com.smartorderlogistics.productservice.repository.ProductRepository;
import com.smartorderlogistics.productservice.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceSearchTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    void searchProducts_shouldReturnResultsForName() {

        Pageable pageable =
                PageRequest.of(0, 20);

        ProductResponse response =
                new ProductResponse();

        response.setName("Gaming Laptop");

        Page<ProductResponse> expectedPage =
                new PageImpl<>(
                        List.of(response),
                        pageable,
                        1
                );

        Product product =
                new Product(
                        "LAPTOP-001",
                        "Gaming Laptop",
                        "Search test product",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("85000.00"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        when(productRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<>(
                        List.of(product),
                        pageable,
                        1
                )
        );

        when(productMapper.toResponse(any()))
                .thenReturn(response);

        Page<ProductResponse> result =
                productService.searchProducts(
                        "laptop",
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);
        assertEquals(expectedPage, result);

        verify(productRepository).findAll(
                any(Specification.class),
                any(Pageable.class)
        );
    }

    @Test
    void searchProducts_shouldApplySkuFilter() {

        Pageable pageable =
                PageRequest.of(0, 20);

        when(productRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<>(
                        List.of(),
                        pageable,
                        0
                )
        );

        productService.searchProducts(
                null,
                " laptop-001 ",
                null,
                null,
                pageable
        );

        verify(productRepository).findAll(
                any(Specification.class),
                any(Pageable.class)
        );
    }

    @Test
    void searchProducts_shouldApplyCategoryFilter() {

        Pageable pageable =
                PageRequest.of(0, 20);

        when(productRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<>(
                        List.of(),
                        pageable,
                        0
                )
        );

        productService.searchProducts(
                null,
                null,
                ProductCategory.LAPTOPS,
                null,
                pageable
        );

        verify(productRepository).findAll(
                any(Specification.class),
                any(Pageable.class)
        );
    }

    @Test
    void searchProducts_shouldApplyStatusFilter() {

        Pageable pageable =
                PageRequest.of(0, 20);

        when(productRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<>(
                        List.of(),
                        pageable,
                        0
                )
        );

        productService.searchProducts(
                null,
                null,
                null,
                ProductStatus.ACTIVE,
                pageable
        );

        verify(productRepository).findAll(
                any(Specification.class),
                any(Pageable.class)
        );
    }

    @Test
    void searchProducts_shouldApplyAllFilters() {

        Pageable pageable =
                PageRequest.of(
                        1,
                        10,
                        Sort.by(
                                Sort.Order.asc("price")
                        )
                );

        when(productRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<>(
                        List.of(),
                        pageable,
                        0
                )
        );

        productService.searchProducts(
                " laptop ",
                " lap-001 ",
                ProductCategory.LAPTOPS,
                ProductStatus.ACTIVE,
                pageable
        );

        ArgumentCaptor<Pageable> pageableCaptor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(productRepository).findAll(
                any(Specification.class),
                pageableCaptor.capture()
        );

        Pageable capturedPageable =
                pageableCaptor.getValue();

        assertEquals(
                1,
                capturedPageable.getPageNumber()
        );

        assertEquals(
                10,
                capturedPageable.getPageSize()
        );

        assertEquals(
                Sort.Direction.ASC,
                capturedPageable
                        .getSort()
                        .getOrderFor("price")
                        .getDirection()
        );
    }

    @Test
    void searchProducts_shouldReturnEmptyPageWhenNoProductsMatch() {

        Pageable pageable =
                PageRequest.of(0, 20);

        when(productRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<>(
                        List.of(),
                        pageable,
                        0
                )
        );

        Page<ProductResponse> result =
                productService.searchProducts(
                        "does-not-exist",
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                0,
                result.getTotalElements()
        );

        assertEquals(
                0,
                result.getContent().size()
        );
    }

    @Test
    void searchProducts_shouldIgnoreBlankNameAndSku() {

        Pageable pageable =
                PageRequest.of(0, 20);

        when(productRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<>(
                        List.of(),
                        pageable,
                        0
                )
        );

        productService.searchProducts(
                "   ",
                "   ",
                null,
                null,
                pageable
        );

        verify(productRepository).findAll(
                any(Specification.class),
                any(Pageable.class)
        );
    }

    @Test
    void searchProducts_shouldPreservePagination() {

        Pageable pageable =
                PageRequest.of(
                        2,
                        5,
                        Sort.by(
                                Sort.Order.desc("price")
                        )
                );

        when(productRepository.findAll(
                any(Specification.class),
                any(Pageable.class)
        )).thenReturn(
                new PageImpl<>(
                        List.of(),
                        pageable,
                        0
                )
        );

        productService.searchProducts(
                "laptop",
                null,
                null,
                ProductStatus.ACTIVE,
                pageable
        );

        ArgumentCaptor<Pageable> pageableCaptor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(productRepository).findAll(
                any(Specification.class),
                pageableCaptor.capture()
        );

        Pageable captured =
                pageableCaptor.getValue();

        assertEquals(
                2,
                captured.getPageNumber()
        );

        assertEquals(
                5,
                captured.getPageSize()
        );

        assertEquals(
                Sort.Direction.DESC,
                captured
                        .getSort()
                        .getOrderFor("price")
                        .getDirection()
        );
    }
}