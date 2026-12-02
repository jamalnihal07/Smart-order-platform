package com.smartorderlogistics.paymentservice.provider;

public record PaymentProviderResult(
        PaymentProviderOutcome outcome,
        PaymentRetryDecision retryDecision,
        String providerPaymentId,
        String failureCode,
        String failureReason
) {
}