package com.smartorderlogistics.productservice.repository;

import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> hasNameContaining(
            String name) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.like(
                        criteriaBuilder.lower(
                                root.get("name")
                        ),
                        "%" +
                        name.toLowerCase(Locale.ROOT) +
                        "%"
                );
    }

    public static Specification<Product> hasSkuContaining(
            String sku) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.like(
                        criteriaBuilder.lower(
                                root.get("sku")
                        ),
                        "%" +
                        sku.toLowerCase(Locale.ROOT) +
                        "%"
                );
    }

    public static Specification<Product> hasCategory(
            ProductCategory category) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(
                        root.get("category"),
                        category
                );
    }

    public static Specification<Product> hasStatus(
            ProductStatus status) {

        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(
                        root.get("status"),
                        status
                );
    }
}