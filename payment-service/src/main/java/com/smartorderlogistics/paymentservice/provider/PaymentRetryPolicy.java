package com.smartorderlogistics.paymentservice.provider;

public interface PaymentRetryPolicy {

    boolean shouldRetry(
            PaymentProviderResult providerResult
    );
}