package com.smartorderlogistics.productservice.dto.request;

import com.smartorderlogistics.productservice.entity.ProductStatus;
import jakarta.validation.constraints.NotNull;

public class ProductStatusUpdateRequest {

    @NotNull(message = "Product status is required")
    private ProductStatus status;

    @NotNull(message = "Product version is required")
    private Long version;

    public ProductStatusUpdateRequest() {
    }

    public ProductStatus getStatus() {
        return status;
    }

    public void setStatus(ProductStatus status) {
        this.status = status;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}