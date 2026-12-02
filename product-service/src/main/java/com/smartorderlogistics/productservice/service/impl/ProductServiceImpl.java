package com.smartorderlogistics.productservice.service.impl;

import com.smartorderlogistics.productservice.dto.request.ProductCreateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductStatusUpdateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductUpdateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import com.smartorderlogistics.productservice.exception.DuplicateProductException;
import com.smartorderlogistics.productservice.exception.ProductNotFoundException;
import com.smartorderlogistics.productservice.exception.ProductVersionConflictException;
import com.smartorderlogistics.productservice.mapper.ProductMapper;
import com.smartorderlogistics.productservice.repository.ProductRepository;
import com.smartorderlogistics.productservice.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    public ProductServiceImpl(
            ProductRepository productRepository,
            ProductMapper productMapper) {

        this.productRepository = productRepository;
        this.productMapper = productMapper;
    }

    @Override
    @Transactional
    public ProductResponse createProduct(
            ProductCreateRequest request) {

        String normalizedSku =
                normalizeSku(request.getSku());

        if (productRepository.existsBySku(normalizedSku)) {
            throw new DuplicateProductException(
                    "Product with SKU '" +
                    normalizedSku +
                    "' already exists."
            );
        }

        request.setSku(normalizedSku);

        request.setCurrency(
                normalizeCurrency(request.getCurrency())
        );

        request.setName(
                request.getName().trim()
        );

        if (request.getDescription() != null) {
            request.setDescription(
                    request.getDescription().trim()
            );
        }

        Product product =
                productMapper.toEntity(request);

        Product savedProduct =
                productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductById(
            UUID productId) {

        Product product =
                productRepository.findById(productId)
                        .orElseThrow(
                                () ->
                                        new ProductNotFoundException(
                                                "Product with ID '" +
                                                productId +
                                                "' not found."
                                        )
                        );

        return productMapper.toResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse getProductBySku(
            String sku) {

        String normalizedSku =
                normalizeSku(sku);

        Product product =
                productRepository.findBySku(normalizedSku)
                        .orElseThrow(
                                () ->
                                        new ProductNotFoundException(
                                                "Product with SKU '" +
                                                normalizedSku +
                                                "' not found."
                                        )
                        );

        return productMapper.toResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProducts(
            Pageable pageable) {

        return productRepository
                .findAll(pageable)
                .map(productMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> searchProducts(
            String name,
            String sku,
            ProductCategory category,
            ProductStatus status,
            Pageable pageable) {

        List<Specification<Product>> specifications =
                new ArrayList<>();

        /*
         * NAME FILTER
         *
         * Performs case-insensitive partial matching.
         *
         * Example:
         *
         * name = "lap"
         *
         * matches:
         * - Laptop Pro
         * - Gaming Laptop
         * - LAPTOP Stand
         */
        if (name != null && !name.isBlank()) {

            String normalizedName =
                    name.trim()
                            .toLowerCase(Locale.ROOT);

            specifications.add(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.like(
                                    criteriaBuilder.lower(
                                            root.get("name")
                                    ),
                                    "%" +
                                    normalizedName +
                                    "%"
                            )
            );
        }

        /*
         * SKU FILTER
         *
         * Performs case-insensitive partial matching.
         *
         * Example:
         *
         * sku = "lap"
         *
         * can match:
         * - LAPTOP-001
         * - LAPTOP-002
         */
        if (sku != null && !sku.isBlank()) {

            String normalizedSku =
                    sku.trim()
                            .toLowerCase(Locale.ROOT);

            specifications.add(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.like(
                                    criteriaBuilder.lower(
                                            root.get("sku")
                                    ),
                                    "%" +
                                    normalizedSku +
                                    "%"
                            )
            );
        }

        /*
         * CATEGORY FILTER
         *
         * Category is an enum, so this is
         * an exact match.
         */
        if (category != null) {

            specifications.add(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    root.get("category"),
                                    category
                            )
            );
        }

        /*
         * STATUS FILTER
         *
         * Status is an enum, so this is
         * an exact match.
         */
        if (status != null) {

            specifications.add(
                    (root, query, criteriaBuilder) ->
                            criteriaBuilder.equal(
                                    root.get("status"),
                                    status
                            )
            );
        }

        /*
         * Combine all supplied filters using AND.
         *
         * Example:
         *
         * name = "laptop"
         * category = LAPTOPS
         * status = ACTIVE
         *
         * becomes:
         *
         * name contains "laptop"
         * AND category = LAPTOPS
         * AND status = ACTIVE
         */
        Specification<Product> specification =
                (root, query, criteriaBuilder) ->
                        criteriaBuilder.conjunction();

        for (Specification<Product> currentSpecification :
                specifications) {

            specification =
                    specification.and(currentSpecification);
        }

        return productRepository
                .findAll(specification, pageable)
                .map(productMapper::toResponse);
    }

    @Override
    @Transactional
    public ProductResponse updateProduct(
            UUID productId,
            ProductUpdateRequest request) {

        Product product =
                productRepository.findById(productId)
                        .orElseThrow(
                                () ->
                                        new ProductNotFoundException(
                                                "Product with ID '" +
                                                productId +
                                                "' not found."
                                        )
                        );

        validateVersion(
                product,
                request.getVersion()
        );

        request.setName(
                request.getName().trim()
        );

        request.setCurrency(
                normalizeCurrency(request.getCurrency())
        );

        if (request.getDescription() != null) {
            request.setDescription(
                    request.getDescription().trim()
            );
        }

        productMapper.updateEntity(
                product,
                request
        );

        Product updatedProduct =
                productRepository.save(product);

        return productMapper.toResponse(updatedProduct);
    }

    @Override
    @Transactional
    public ProductResponse updateProductStatus(
            UUID productId,
            ProductStatusUpdateRequest request) {

        Product product =
                productRepository.findById(productId)
                        .orElseThrow(
                                () ->
                                        new ProductNotFoundException(
                                                "Product with ID '" +
                                                productId +
                                                "' not found."
                                        )
                        );

        validateVersion(
                product,
                request.getVersion()
        );

        product.setStatus(
                request.getStatus()
        );

        Product updatedProduct =
                productRepository.save(product);

        return productMapper.toResponse(updatedProduct);
    }

    private void validateVersion(
            Product product,
            Long requestedVersion) {

        if (!product.getVersion().equals(requestedVersion)) {

            throw new ProductVersionConflictException(
                    "Product has been modified by another request. " +
                    "Expected version " +
                    requestedVersion +
                    " but current version is " +
                    product.getVersion() +
                    "."
            );
        }
    }

    private String normalizeSku(String sku) {

        if (sku == null) {
            return null;
        }

        return sku.trim()
                .toUpperCase(Locale.ROOT);
    }

    private String normalizeCurrency(
            String currency) {

        if (currency == null) {
            return null;
        }

        return currency.trim()
                .toUpperCase(Locale.ROOT);
    }
}