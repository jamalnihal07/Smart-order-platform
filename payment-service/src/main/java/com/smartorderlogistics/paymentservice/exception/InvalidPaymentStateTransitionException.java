package com.smartorderlogistics.paymentservice.exception;

public class InvalidPaymentStateTransitionException extends PaymentException {

    public InvalidPaymentStateTransitionException(
            String message) {
        super(message);
    }
}