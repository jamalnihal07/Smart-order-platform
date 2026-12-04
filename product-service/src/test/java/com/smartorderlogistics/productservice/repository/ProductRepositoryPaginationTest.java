package com.smartorderlogistics.productservice.repository;

import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductRepositoryPaginationTest {

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
    }

    @Test
    void findAll_shouldReturnCorrectFirstPage() {

        productRepository.saveAll(
                List.of(
                        createProduct(
                                "PAGE-001",
                                "Product One",
                                new BigDecimal("100.00")
                        ),
                        createProduct(
                                "PAGE-002",
                                "Product Two",
                                new BigDecimal("200.00")
                        ),
                        createProduct(
                                "PAGE-003",
                                "Product Three",
                                new BigDecimal("300.00")
                        ),
                        createProduct(
                                "PAGE-004",
                                "Product Four",
                                new BigDecimal("400.00")
                        ),
                        createProduct(
                                "PAGE-005",
                                "Product Five",
                                new BigDecimal("500.00")
                        )
                )
        );

        Page<Product> result =
                productRepository.findAll(
                        PageRequest.of(
                                0,
                                2,
                                Sort.by(
                                        Sort.Order.desc("price")
                                )
                        )
                );

        assertThat(result.getContent())
                .hasSize(2);

        assertThat(result.getContent().get(0).getSku())
                .isEqualTo("PAGE-005");

        assertThat(result.getContent().get(1).getSku())
                .isEqualTo("PAGE-004");

        assertThat(result.getTotalElements())
                .isEqualTo(5);

        assertThat(result.getTotalPages())
                .isEqualTo(3);
    }

    @Test
    void findAll_shouldReturnSecondPageCorrectly() {

        productRepository.saveAll(
                List.of(
                        createProduct(
                                "PAGE-101",
                                "Product One",
                                new BigDecimal("100.00")
                        ),
                        createProduct(
                                "PAGE-102",
                                "Product Two",
                                new BigDecimal("200.00")
                        ),
                        createProduct(
                                "PAGE-103",
                                "Product Three",
                                new BigDecimal("300.00")
                        ),
                        createProduct(
                                "PAGE-104",
                                "Product Four",
                                new BigDecimal("400.00")
                        ),
                        createProduct(
                                "PAGE-105",
                                "Product Five",
                                new BigDecimal("500.00")
                        )
                )
        );

        Page<Product> result =
                productRepository.findAll(
                        PageRequest.of(
                                1,
                                2,
                                Sort.by(
                                        Sort.Order.desc("price")
                                )
                        )
                );

        assertThat(result.getContent())
                .hasSize(2);

        assertThat(result.getContent().get(0).getSku())
                .isEqualTo("PAGE-103");

        assertThat(result.getContent().get(1).getSku())
                .isEqualTo("PAGE-102");

        assertThat(result.getNumber())
                .isEqualTo(1);

        assertThat(result.getSize())
                .isEqualTo(2);

        assertThat(result.getTotalElements())
                .isEqualTo(5);

        assertThat(result.getTotalPages())
                .isEqualTo(3);
    }

    @Test
    void findAll_shouldReturnLastPartialPage() {

        productRepository.saveAll(
                List.of(
                        createProduct(
                                "PAGE-201",
                                "Product One",
                                new BigDecimal("100.00")
                        ),
                        createProduct(
                                "PAGE-202",
                                "Product Two",
                                new BigDecimal("200.00")
                        ),
                        createProduct(
                                "PAGE-203",
                                "Product Three",
                                new BigDecimal("300.00")
                        ),
                        createProduct(
                                "PAGE-204",
                                "Product Four",
                                new BigDecimal("400.00")
                        ),
                        createProduct(
                                "PAGE-205",
                                "Product Five",
                                new BigDecimal("500.00")
                        )
                )
        );

        Page<Product> result =
                productRepository.findAll(
                        PageRequest.of(
                                2,
                                2,
                                Sort.by(
                                        Sort.Order.desc("price")
                                )
                        )
                );

        assertThat(result.getContent())
                .hasSize(1);

        assertThat(result.getContent().get(0).getSku())
                .isEqualTo("PAGE-201");

        assertThat(result.getNumber())
                .isEqualTo(2);

        assertThat(result.getTotalElements())
                .isEqualTo(5);

        assertThat(result.getTotalPages())
                .isEqualTo(3);
    }

    @Test
    void findAll_shouldReturnEmptyPageWhenPageIsBeyondAvailableData() {

        productRepository.saveAll(
                List.of(
                        createProduct(
                                "PAGE-301",
                                "Product One",
                                new BigDecimal("100.00")
                        ),
                        createProduct(
                                "PAGE-302",
                                "Product Two",
                                new BigDecimal("200.00")
                        )
                )
        );

        Page<Product> result =
                productRepository.findAll(
                        PageRequest.of(
                                5,
                                2,
                                Sort.by(
                                        Sort.Order.desc("price")
                                )
                        )
                );

        assertThat(result.getContent())
                .isEmpty();

        assertThat(result.getNumber())
                .isEqualTo(5);

        assertThat(result.getTotalElements())
                .isEqualTo(2);

        assertThat(result.getTotalPages())
                .isEqualTo(1);
    }

    @Test
    void findAll_shouldSupportAscendingSorting() {

        productRepository.saveAll(
                List.of(
                        createProduct(
                                "SORT-001",
                                "Product One",
                                new BigDecimal("300.00")
                        ),
                        createProduct(
                                "SORT-002",
                                "Product Two",
                                new BigDecimal("100.00")
                        ),
                        createProduct(
                                "SORT-003",
                                "Product Three",
                                new BigDecimal("200.00")
                        )
                )
        );

        Page<Product> result =
                productRepository.findAll(
                        PageRequest.of(
                                0,
                                10,
                                Sort.by(
                                        Sort.Order.asc("price")
                                )
                        )
                );

        assertThat(result.getContent())
                .extracting(Product::getSku)
                .containsExactly(
                        "SORT-002",
                        "SORT-003",
                        "SORT-001"
                );
    }

    @Test
    void findAll_shouldSupportMultipleSortFields() {

        Product first =
                createProduct(
                        "MULTI-001",
                        "First Product",
                        new BigDecimal("500.00")
                );

        Product second =
                createProduct(
                        "MULTI-002",
                        "Second Product",
                        new BigDecimal("500.00")
                );

        Product third =
                createProduct(
                        "MULTI-003",
                        "Third Product",
                        new BigDecimal("300.00")
                );

        productRepository.saveAll(
                List.of(first, second, third)
        );

        Page<Product> result =
                productRepository.findAll(
                        PageRequest.of(
                                0,
                                10,
                                Sort.by(
                                        Sort.Order.desc("price"),
                                        Sort.Order.desc("id")
                                )
                        )
                );

        assertThat(result.getContent())
                .hasSize(3);

        assertThat(result.getContent().get(0).getPrice())
                .isEqualByComparingTo("500.00");

        assertThat(result.getContent().get(1).getPrice())
                .isEqualByComparingTo("500.00");

        assertThat(result.getContent().get(2).getPrice())
                .isEqualByComparingTo("300.00");

        assertThat(result.getContent().get(0).getId().toString())
                .isGreaterThan(
                        result.getContent().get(1).getId().toString()
                );
    }

    private Product createProduct(
            String sku,
            String name,
            BigDecimal price) {

        return new Product(
                sku,
                name,
                "Pagination test product",
                ProductCategory.ELECTRONICS,
                price,
                "INR",
                ProductStatus.ACTIVE
        );
    }
}