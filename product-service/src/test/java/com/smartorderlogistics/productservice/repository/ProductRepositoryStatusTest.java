package com.smartorderlogistics.productservice.repository;

import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductRepositoryStatusTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void save_shouldPersistInactiveStatus() {

        Product product = new Product(
                "STATUS-001",
                "Status Test Product",
                "Repository status test",
                ProductCategory.ELECTRONICS,
                new BigDecimal("1000.0000"),
                "INR",
                ProductStatus.ACTIVE
        );

        Product savedProduct =
                productRepository.saveAndFlush(product);

        savedProduct.setStatus(ProductStatus.INACTIVE);

        productRepository.saveAndFlush(savedProduct);

        Product persistedProduct =
                productRepository
                        .findById(savedProduct.getId())
                        .orElseThrow();

        assertEquals(
                ProductStatus.INACTIVE,
                persistedProduct.getStatus()
        );
    }

    @Test
    void save_shouldPersistActiveStatus() {

        Product product = new Product(
                "STATUS-002",
                "Active Status Product",
                "Repository active status test",
                ProductCategory.ELECTRONICS,
                new BigDecimal("2000.0000"),
                "INR",
                ProductStatus.INACTIVE
        );

        Product savedProduct =
                productRepository.saveAndFlush(product);

        savedProduct.setStatus(ProductStatus.ACTIVE);

        productRepository.saveAndFlush(savedProduct);

        Product persistedProduct =
                productRepository
                        .findById(savedProduct.getId())
                        .orElseThrow();

        assertEquals(
                ProductStatus.ACTIVE,
                persistedProduct.getStatus()
        );
    }

    @Test
    void save_shouldNotChangeSkuWhenStatusChanges() {

        Product product = new Product(
                "STATUS-003",
                "SKU Preservation Product",
                "SKU must remain unchanged",
                ProductCategory.LAPTOPS,
                new BigDecimal("50000.0000"),
                "INR",
                ProductStatus.ACTIVE
        );

        Product savedProduct =
                productRepository.saveAndFlush(product);

        savedProduct.setStatus(ProductStatus.INACTIVE);

        productRepository.saveAndFlush(savedProduct);

        Product persistedProduct =
                productRepository
                        .findById(savedProduct.getId())
                        .orElseThrow();

        assertEquals(
                "STATUS-003",
                persistedProduct.getSku()
        );

        assertEquals(
                ProductStatus.INACTIVE,
                persistedProduct.getStatus()
        );

        assertTrue(
                persistedProduct.getId() != null
        );
    }
}