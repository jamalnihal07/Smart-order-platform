package com.smartorderlogistics.paymentservice.exception;

public class RefundNotFoundException
        extends RefundException {

    public RefundNotFoundException(String message) {
        super(message);
    }
}