package com.smartorderlogistics.orderservice.exception;

import java.util.UUID;

public class ProductPricingUnavailableException extends RuntimeException {

    public ProductPricingUnavailableException(UUID productId) {
        super("Authoritative pricing is currently unavailable for product: " + productId);
    }
}