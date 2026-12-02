package com.smartorderlogistics.paymentservice.provider;

public record PaymentProviderStatusResult(
        PaymentProviderOutcome outcome,
        String providerPaymentId,
        String failureCode,
        String failureReason
) {

    public PaymentProviderStatusResult {
        if (outcome == null) {
            throw new IllegalArgumentException(
                    "Provider outcome must not be null."
            );
        }
    }

    public static PaymentProviderStatusResult success(
            String providerPaymentId) {

        return new PaymentProviderStatusResult(
                PaymentProviderOutcome.SUCCESS,
                providerPaymentId,
                null,
                null
        );
    }

    public static PaymentProviderStatusResult failed(
            String failureCode,
            String failureReason) {

        return new PaymentProviderStatusResult(
                PaymentProviderOutcome.FAILED,
                null,
                failureCode,
                failureReason
        );
    }

    public static PaymentProviderStatusResult unknown(
            String failureCode,
            String failureReason) {

        return new PaymentProviderStatusResult(
                PaymentProviderOutcome.UNKNOWN,
                null,
                failureCode,
                failureReason
        );
    }
}