package com.smartorderlogistics.paymentservice.provider;

public interface RefundRetryPolicy {

    boolean shouldRetry(
            RefundProviderResult providerResult
    );
}