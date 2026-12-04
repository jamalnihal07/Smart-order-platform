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

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductRepositorySearchTest {

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void setUp() {

        productRepository.deleteAll();

        productRepository.save(
                new Product(
                        "LAPTOP-001",
                        "Gaming Laptop",
                        "High performance laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("85000.0000"),
                        "INR",
                        ProductStatus.ACTIVE
                )
        );

        productRepository.save(
                new Product(
                        "LAPTOP-002",
                        "Business Laptop",
                        "Business productivity laptop",
                        ProductCategory.LAPTOPS,
                        new BigDecimal("65000.0000"),
                        "INR",
                        ProductStatus.ACTIVE
                )
        );

        productRepository.save(
                new Product(
                        "MOBILE-001",
                        "Gaming Phone",
                        "High performance mobile",
                        ProductCategory.MOBILE,
                        new BigDecimal("45000.0000"),
                        "INR",
                        ProductStatus.INACTIVE
                )
        );
    }

    @Test
    void searchByName_shouldReturnMatchingProducts() {

        Page<Product> result =
                productRepository.findAll(
                        ProductSpecification
                                .hasNameContaining("laptop"),
                        PageRequest.of(0, 20)
                );

        assertEquals(
                2,
                result.getTotalElements()
        );
    }

    @Test
    void searchByName_shouldBeCaseInsensitive() {

        Page<Product> result =
                productRepository.findAll(
                        ProductSpecification
                                .hasNameContaining("LAPTOP"),
                        PageRequest.of(0, 20)
                );

        assertEquals(
                2,
                result.getTotalElements()
        );
    }

    @Test
    void searchBySku_shouldReturnMatchingProduct() {

        Page<Product> result =
                productRepository.findAll(
                        ProductSpecification
                                .hasSkuContaining("laptop-001"),
                        PageRequest.of(0, 20)
                );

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
    void searchByCategory_shouldReturnMatchingProducts() {

        Page<Product> result =
                productRepository.findAll(
                        ProductSpecification
                                .hasCategory(
                                        ProductCategory.LAPTOPS
                                ),
                        PageRequest.of(0, 20)
                );

        assertEquals(
                2,
                result.getTotalElements()
        );
    }

    @Test
    void searchByStatus_shouldReturnMatchingProducts() {

        Page<Product> result =
                productRepository.findAll(
                        ProductSpecification
                                .hasStatus(
                                        ProductStatus.ACTIVE
                                ),
                        PageRequest.of(0, 20)
                );

        assertEquals(
                2,
                result.getTotalElements()
        );
    }

    @Test
    void combinedSpecifications_shouldUseAndLogic() {

        var specification =
                ProductSpecification
                        .hasNameContaining("laptop")
                        .and(
                                ProductSpecification
                                        .hasCategory(
                                                ProductCategory.LAPTOPS
                                        )
                        )
                        .and(
                                ProductSpecification
                                        .hasStatus(
                                                ProductStatus.ACTIVE
                                        )
                        );

        Page<Product> result =
                productRepository.findAll(
                        specification,
                        PageRequest.of(0, 20)
                );

        assertEquals(
                2,
                result.getTotalElements()
        );
    }

    @Test
    void search_shouldSupportPagination() {

        Page<Product> result =
                productRepository.findAll(
                        ProductSpecification
                                .hasCategory(
                                        ProductCategory.LAPTOPS
                                ),
                        PageRequest.of(
                                0,
                                1,
                                Sort.by(
                                        Sort.Order.asc("price")
                                )
                        )
                );

        assertEquals(
                1,
                result.getContent().size()
        );

        assertEquals(
                2,
                result.getTotalElements()
        );

        assertEquals(
                "Business Laptop",
                result.getContent()
                        .get(0)
                        .getName()
        );
    }

    @Test
    void searchWithNoMatchingProducts_shouldReturnEmptyPage() {

        Page<Product> result =
                productRepository.findAll(
                        ProductSpecification
                                .hasNameContaining(
                                        "does-not-exist"
                                ),
                        PageRequest.of(0, 20)
                );

        assertEquals(
                0,
                result.getTotalElements()
        );

        assertEquals(
                0,
                result.getContent().size()
        );
    }
}