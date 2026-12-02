package com.smartorderlogistics.paymentservice.exception;

public class RefundAmountExceededException
        extends RefundException {

    public RefundAmountExceededException(
            String message) {

        super(message);
    }
}