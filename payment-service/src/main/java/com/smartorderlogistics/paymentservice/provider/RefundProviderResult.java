package com.smartorderlogistics.paymentservice.provider;

public record RefundProviderResult(

        RefundProviderOutcome outcome,

        PaymentRetryDecision retryDecision,

        String providerRefundId,

        String failureCode,

        String failureReason
) {
}