package com.smartorderlogistics.productservice.repository;

import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProductRepositoryUpdateTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void save_shouldUpdateExistingProduct() {

        Product product =
                new Product(
                        "UPDATE-001",
                        "Original Product",
                        "Original description",
                        ProductCategory.ELECTRONICS,
                        new BigDecimal("1000.00"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        Product savedProduct =
                productRepository.saveAndFlush(product);

        assertThat(savedProduct.getId())
                .isNotNull();

        assertThat(savedProduct.getCreatedAt())
                .isNotNull();

        assertThat(savedProduct.getUpdatedAt())
                .isNotNull();

        var originalCreatedAt =
                savedProduct.getCreatedAt();

        savedProduct.setName("Updated Product");
        savedProduct.setDescription(
                "Updated description"
        );
        savedProduct.setCategory(
                ProductCategory.LAPTOPS
        );
        savedProduct.setPrice(
                new BigDecimal("2500.00")
        );
        savedProduct.setCurrency("USD");

        Product updatedProduct =
                productRepository.saveAndFlush(
                        savedProduct
                );

        assertThat(updatedProduct.getId())
                .isEqualTo(savedProduct.getId());

        assertThat(updatedProduct.getSku())
                .isEqualTo("UPDATE-001");

        assertThat(updatedProduct.getName())
                .isEqualTo("Updated Product");

        assertThat(updatedProduct.getDescription())
                .isEqualTo("Updated description");

        assertThat(updatedProduct.getCategory())
                .isEqualTo(ProductCategory.LAPTOPS);

        assertThat(updatedProduct.getPrice())
                .isEqualByComparingTo("2500.00");

        assertThat(updatedProduct.getCurrency())
                .isEqualTo("USD");

        assertThat(updatedProduct.getStatus())
                .isEqualTo(ProductStatus.ACTIVE);

        assertThat(updatedProduct.getCreatedAt())
                .isEqualTo(originalCreatedAt);

        assertThat(updatedProduct.getUpdatedAt())
                .isNotNull();
    }

    @Test
    void save_shouldPreserveSkuWhenUpdatingProduct() {

        Product product =
                new Product(
                        "IMMUTABLE-SKU-001",
                        "Original Product",
                        "Original description",
                        ProductCategory.ELECTRONICS,
                        new BigDecimal("1000.00"),
                        "INR",
                        ProductStatus.ACTIVE
                );

        Product savedProduct =
                productRepository.saveAndFlush(product);

        String originalSku =
                savedProduct.getSku();

        savedProduct.setName(
                "Updated Product"
        );

        Product updatedProduct =
                productRepository.saveAndFlush(
                        savedProduct
                );

        assertThat(updatedProduct.getSku())
                .isEqualTo(originalSku);
    }

    @Test
    void save_shouldPreserveStatusWhenUpdatingProduct() {

        Product product =
                new Product(
                        "STATUS-UPDATE-001",
                        "Original Product",
                        "Original description",
                        ProductCategory.ELECTRONICS,
                        new BigDecimal("1000.00"),
                        "INR",
                        ProductStatus.INACTIVE
                );

        Product savedProduct =
                productRepository.saveAndFlush(product);

        savedProduct.setName(
                "Updated Product"
        );

        Product updatedProduct =
                productRepository.saveAndFlush(
                        savedProduct
                );

        assertThat(updatedProduct.getStatus())
                .isEqualTo(ProductStatus.INACTIVE);
    }
}