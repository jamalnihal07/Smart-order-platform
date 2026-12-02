package com.smartorderlogistics.paymentservice.provider;

import org.springframework.stereotype.Component;

@Component
public class DefaultRefundRetryPolicy
        implements RefundRetryPolicy {

    @Override
    public boolean shouldRetry(
            RefundProviderResult providerResult) {

        return providerResult.outcome()
                == RefundProviderOutcome.FAILED
                && providerResult.retryDecision()
                == PaymentRetryDecision.RETRYABLE;
    }
}