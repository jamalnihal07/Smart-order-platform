package com.smartorderlogistics.productservice.mapper;

import com.smartorderlogistics.productservice.dto.request.ProductCreateRequest;
import com.smartorderlogistics.productservice.dto.request.ProductUpdateRequest;
import com.smartorderlogistics.productservice.dto.response.ProductResponse;
import com.smartorderlogistics.productservice.entity.Product;
import com.smartorderlogistics.productservice.entity.ProductStatus;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toEntity(
            ProductCreateRequest request) {

        if (request == null) {
            return null;
        }

        return new Product(
                request.getSku(),
                request.getName(),
                request.getDescription(),
                request.getCategory(),
                request.getPrice(),
                request.getCurrency(),
                ProductStatus.ACTIVE
        );
    }

    public void updateEntity(
            Product product,
            ProductUpdateRequest request) {

        if (product == null || request == null) {
            return;
        }

        product.setName(
                request.getName()
        );

        product.setDescription(
                request.getDescription()
        );

        product.setCategory(
                request.getCategory()
        );

        product.setPrice(
                request.getPrice()
        );

        product.setCurrency(
                request.getCurrency()
        );
    }

    public ProductResponse toResponse(
            Product product) {

        if (product == null) {
            return null;
        }

        ProductResponse response =
                new ProductResponse();

        response.setId(
                product.getId()
        );

        response.setSku(
                product.getSku()
        );

        response.setName(
                product.getName()
        );

        response.setDescription(
                product.getDescription()
        );

        response.setCategory(
                product.getCategory()
        );

        response.setPrice(
                product.getPrice()
        );

        response.setCurrency(
                product.getCurrency()
        );

        response.setStatus(
                product.getStatus()
        );

        response.setCreatedAt(
                product.getCreatedAt()
        );

        response.setUpdatedAt(
                product.getUpdatedAt()
        );

        response.setVersion(
                product.getVersion()
        );

        return response;
    }
}