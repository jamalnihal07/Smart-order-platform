package com.smartorderlogistics.productservice.service;

import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.repository.ProductRepository;
import com.smartorderlogistics.productservice.service.impl.ProductServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class ProductSearchIntegrationTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductServiceImpl productService;

    @BeforeEach
    void setUp() {

        productRepository.deleteAll();

        productRepository.saveAllAndFlush(
                List.of(
                        createProduct(
                                "LAPTOP-001",
                                "Dell Gaming Laptop",
                                ProductCategory.LAPTOPS,
                                ProductStatus.ACTIVE,
                                "75000.00"
                        ),
                        createProduct(
                                "LAPTOP-002",
                                "HP Business Laptop",
                                ProductCategory.LAPTOPS,
                                ProductStatus.ACTIVE,
                                "65000.00"
                        ),
                        createProduct(
                                "LAPTOP-003",
                                "Lenovo Laptop",
                                ProductCategory.LAPTOPS,
                                ProductStatus.INACTIVE,
                                "55000.00"
                        ),
                        createProduct(
                                "PHONE-001",
                                "Samsung Galaxy Phone",
                                ProductCategory.MOBILE,
                                ProductStatus.ACTIVE,
                                "45000.00"
                        ),
                        createProduct(
                                "FURN-001",
                                "Office Chair",
                                ProductCategory.FURNITURE,
                                ProductStatus.ACTIVE,
                                "12000.00"
                        )
                )
        );
    }

    @Test
    void searchProducts_shouldFilterByNameCaseInsensitively() {

        Pageable pageable =
                PageRequest.of(0, 20);

        Page<ProductResponse> result =
                productService.searchProducts(
                        "gaming laptop",
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                1,
                result.getTotalElements()
        );

        assertEquals(
                "LAPTOP-001",
                result.getContent()
                        .get(0)
                        .getSku()
        );
    }

    @Test
    void searchProducts_shouldFilterBySkuCaseInsensitively() {

        Pageable pageable =
                PageRequest.of(0, 20);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        "laptop-002",
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                1,
                result.getTotalElements()
        );

        assertEquals(
                "LAPTOP-002",
                result.getContent()
                        .get(0)
                        .getSku()
        );
    }

    @Test
    void searchProducts_shouldFilterByCategory() {

        Pageable pageable =
                PageRequest.of(0, 20);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        ProductCategory.LAPTOPS,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                3,
                result.getTotalElements()
        );

        assertEquals(
                3,
                result.getContent().size()
        );

        result.getContent()
                .forEach(product ->
                        assertEquals(
                                ProductCategory.LAPTOPS,
                                product.getCategory()
                        )
                );
    }

    @Test
    void searchProducts_shouldFilterByStatus() {

        Pageable pageable =
                PageRequest.of(0, 20);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        null,
                        ProductStatus.ACTIVE,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                4,
                result.getTotalElements()
        );

        result.getContent()
                .forEach(product ->
                        assertEquals(
                                ProductStatus.ACTIVE,
                                product.getStatus()
                        )
                );
    }

    @Test
    void searchProducts_shouldApplyCategoryAndStatusTogether() {

        Pageable pageable =
                PageRequest.of(0, 20);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        ProductCategory.LAPTOPS,
                        ProductStatus.ACTIVE,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                2,
                result.getTotalElements()
        );

        assertEquals(
                2,
                result.getContent().size()
        );

        result.getContent()
                .forEach(product -> {

                    assertEquals(
                            ProductCategory.LAPTOPS,
                            product.getCategory()
                    );

                    assertEquals(
                            ProductStatus.ACTIVE,
                            product.getStatus()
                    );
                });
    }

    @Test
    void searchProducts_shouldReturnAllProductsWhenNoFiltersProvided() {

        Pageable pageable =
                PageRequest.of(0, 20);

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                5,
                result.getTotalElements()
        );

        assertEquals(
                5,
                result.getContent().size()
        );
    }

    @Test
    void searchProducts_shouldReturnEmptyPageWhenNoProductMatches() {

        Pageable pageable =
                PageRequest.of(0, 20);

        Page<ProductResponse> result =
                productService.searchProducts(
                        "ProductThatDoesNotExist",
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
    void searchProducts_shouldApplyPaginationCorrectly() {

        Pageable pageable =
                PageRequest.of(
                        0,
                        2,
                        Sort.by(
                                Sort.Direction.ASC,
                                "sku"
                        )
                );

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                5,
                result.getTotalElements()
        );

        assertEquals(
                2,
                result.getContent().size()
        );

        assertEquals(
                0,
                result.getNumber()
        );

        assertEquals(
                2,
                result.getSize()
        );

        assertEquals(
                3,
                result.getTotalPages()
        );

        assertEquals(
                "FURN-001",
                result.getContent()
                        .get(0)
                        .getSku()
        );

        assertEquals(
                "LAPTOP-001",
                result.getContent()
                        .get(1)
                        .getSku()
        );
    }

    @Test
    void searchProducts_shouldApplySortingCorrectly() {

        Pageable pageable =
                PageRequest.of(
                        0,
                        20,
                        Sort.by(
                                Sort.Direction.ASC,
                                "price"
                        )
                );

        Page<ProductResponse> result =
                productService.searchProducts(
                        null,
                        null,
                        null,
                        null,
                        pageable
                );

        assertNotNull(result);

        assertEquals(
                5,
                result.getTotalElements()
        );

        assertEquals(
                "FURN-001",
                result.getContent()
                        .get(0)
                        .getSku()
        );

        assertEquals(
                "PHONE-001",
                result.getContent()
                        .get(1)
                        .getSku()
        );

        assertEquals(
                "LAPTOP-003",
                result.getContent()
                        .get(2)
                        .getSku()
        );

        assertEquals(
                "LAPTOP-002",
                result.getContent()
                        .get(3)
                        .getSku()
        );

        assertEquals(
                "LAPTOP-001",
                result.getContent()
                        .get(4)
                        .getSku()
        );
    }

    private Product createProduct(
            String sku,
            String name,
            ProductCategory category,
            ProductStatus status,
            String price) {

        return new Product(
                sku,
                name,
                "Integration test product",
                category,
                new BigDecimal(price),
                "INR",
                status
        );
    }
}