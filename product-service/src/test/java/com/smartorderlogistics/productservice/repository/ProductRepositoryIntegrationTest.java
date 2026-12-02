package com.smartorderlogistics.productservice.repository;

import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.annotation.Rollback;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
@Rollback
class ProductRepositoryIntegrationTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void save_shouldPersistProductSuccessfully() {

        Product product =
                createProduct("LAPTOP-001");

        Product savedProduct =
                productRepository.saveAndFlush(product);

        assertNotNull(
                savedProduct.getId()
        );

        assertEquals(
                "LAPTOP-001",
                savedProduct.getSku()
        );

        assertEquals(
                "Dell Laptop",
                savedProduct.getName()
        );

        assertEquals(
                ProductCategory.LAPTOPS,
                savedProduct.getCategory()
        );

        assertEquals(
                new BigDecimal("75000.00"),
                savedProduct.getPrice()
        );

        assertEquals(
                "INR",
                savedProduct.getCurrency()
        );

        assertEquals(
                ProductStatus.ACTIVE,
                savedProduct.getStatus()
        );

        assertNotNull(
                savedProduct.getCreatedAt()
        );

        assertNotNull(
                savedProduct.getUpdatedAt()
        );
    }

    @Test
    void findById_shouldReturnPersistedProduct() {

        Product product =
                createProduct("LAPTOP-002");

        Product savedProduct =
                productRepository.saveAndFlush(product);

        UUID productId =
                savedProduct.getId();

        Optional<Product> result =
                productRepository.findById(productId);

        assertTrue(
                result.isPresent()
        );

        Product foundProduct =
                result.get();

        assertEquals(
                productId,
                foundProduct.getId()
        );

        assertEquals(
                "LAPTOP-002",
                foundProduct.getSku()
        );

        assertEquals(
                "Dell Laptop",
                foundProduct.getName()
        );
    }

    @Test
    void findBySku_shouldReturnPersistedProduct() {

        Product product =
                createProduct("LAPTOP-003");

        productRepository.saveAndFlush(product);

        Optional<Product> result =
                productRepository.findBySku(
                        "LAPTOP-003"
                );

        assertTrue(
                result.isPresent()
        );

        Product foundProduct =
                result.get();

        assertEquals(
                "LAPTOP-003",
                foundProduct.getSku()
        );

        assertEquals(
                "Dell Laptop",
                foundProduct.getName()
        );
    }

    @Test
    void findBySku_shouldReturnEmptyWhenProductDoesNotExist() {

        Optional<Product> result =
                productRepository.findBySku(
                        "LAPTOP-NOT-EXIST"
                );

        assertTrue(
                result.isEmpty()
        );
    }

    @Test
    void existsBySku_shouldReturnTrueForExistingSku() {

        Product product =
                createProduct("LAPTOP-004");

        productRepository.saveAndFlush(product);

        boolean exists =
                productRepository.existsBySku(
                        "LAPTOP-004"
                );

        assertTrue(
                exists
        );
    }

    @Test
    void existsBySku_shouldReturnFalseForNonExistingSku() {

        boolean exists =
                productRepository.existsBySku(
                        "LAPTOP-NOT-EXIST"
                );

        assertTrue(
                !exists
        );
    }

    @Test
    void save_shouldRejectDuplicateSku() {

        Product firstProduct =
                createProduct("LAPTOP-005");

        productRepository.saveAndFlush(
                firstProduct
        );

        Product duplicateProduct =
                createProduct("LAPTOP-005");

        assertThrows(
                DataIntegrityViolationException.class,
                () ->
                        productRepository.saveAndFlush(
                                duplicateProduct
                        )
        );
    }

    private Product createProduct(
            String sku) {

        return new Product(
                sku,
                "Dell Laptop",
                "Integration test product",
                ProductCategory.LAPTOPS,
                new BigDecimal("75000.00"),
                "INR",
                ProductStatus.ACTIVE
        );
    }
}