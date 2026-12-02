package com.smartorderlogistics.productservice.service;

import com.smartorderlogistics.productservice.dto.request.ProductCreateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductStatusUpdateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductUpdateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.ProductCategory;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ProductService {

    ProductResponse createProduct(ProductCreateRequest request);

    ProductResponse getProductById(UUID productId);

    ProductResponse getProductBySku(String sku);

    Page<ProductResponse> getAllProducts(Pageable pageable);

    Page<ProductResponse> searchProducts(
            String name,
            String sku,
            ProductCategory category,
            ProductStatus status,
            Pageable pageable
    );

    ProductResponse updateProduct(
            UUID productId,
            ProductUpdateRequest request
    );

    ProductResponse updateProductStatus(
            UUID productId,
            ProductStatusUpdateRequest request
    );
}