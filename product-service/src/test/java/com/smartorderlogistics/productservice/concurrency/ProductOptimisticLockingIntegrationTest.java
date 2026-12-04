package com.smartorderlogistics.productservice.concurrency;

import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.repository.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class ProductOptimisticLockingIntegrationTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private UUID productId;

    @BeforeEach
    void setUp() {

        transactionTemplate.executeWithoutResult(
                status ->
                        productRepository.findBySku("LOCK-TEST-001")
                                .ifPresent(productRepository::delete)
        );

        productId =
                transactionTemplate.execute(
                        status -> {

                            Product product =
                                    new Product(
                                            "LOCK-TEST-001",
                                            "Concurrency Test Product",
                                            "Product used for optimistic locking tests",
                                            ProductCategory.ELECTRONICS,
                                            new BigDecimal("50000.0000"),
                                            "INR",
                                            ProductStatus.ACTIVE
                                    );

                            Product savedProduct =
                                    productRepository.saveAndFlush(
                                            product
                                    );

                            return savedProduct.getId();
                        }
                );

        assertNotNull(productId);
    }

    @AfterEach
    void cleanUp() {

        if (productId != null) {
            transactionTemplate.executeWithoutResult(
                    status ->
                            productRepository.deleteById(productId)
            );
        }
    }

    @Test
    void concurrentUpdates_shouldRejectStaleEntity() {

        Product productSnapshotA =
                transactionTemplate.execute(
                        status ->
                                productRepository
                                        .findById(productId)
                                        .orElseThrow()
                );

        Product productSnapshotB =
                transactionTemplate.execute(
                        status ->
                                productRepository
                                        .findById(productId)
                                        .orElseThrow()
                );

        assertEquals(
                productSnapshotA.getVersion(),
                productSnapshotB.getVersion()
        );

        Long originalVersion =
                productSnapshotA.getVersion();

        productSnapshotA.setPrice(
                new BigDecimal("55000.0000")
        );

        transactionTemplate.executeWithoutResult(
                status -> {

                    productRepository.saveAndFlush(
                            productSnapshotA
                    );
                }
        );

        Product updatedProduct =
                transactionTemplate.execute(
                        status ->
                                productRepository
                                        .findById(productId)
                                        .orElseThrow()
                );

        assertEquals(
                originalVersion + 1,
                updatedProduct.getVersion()
        );

        assertEquals(
                new BigDecimal("55000.0000"),
                updatedProduct.getPrice()
        );

        productSnapshotB.setName(
                "Stale Concurrency Update"
        );

        assertThrows(
                ObjectOptimisticLockingFailureException.class,
                () ->
                        transactionTemplate.executeWithoutResult(
                                status -> {

                                    productRepository
                                            .saveAndFlush(
                                                    productSnapshotB
                                            );
                                }
                        )
        );

        Product finalProduct =
                transactionTemplate.execute(
                        status ->
                                productRepository
                                        .findById(productId)
                                        .orElseThrow()
                );

        assertEquals(
                "Concurrency Test Product",
                finalProduct.getName()
        );

        assertEquals(
                new BigDecimal("55000.0000"),
                finalProduct.getPrice()
        );

        assertEquals(
                originalVersion + 1,
                finalProduct.getVersion()
        );
    }
}