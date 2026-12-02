package com.smartorderlogistics.productservice.exception;

public class ProductVersionConflictException
        extends RuntimeException {

    public ProductVersionConflictException(String message) {
        super(message);
    }
}