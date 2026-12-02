package com.smartorderlogistics.paymentservice.provider;

import org.springframework.stereotype.Component;

@Component
public class DefaultPaymentRetryPolicy
        implements PaymentRetryPolicy {

    @Override
    public boolean shouldRetry(
            PaymentProviderResult providerResult) {

        return providerResult.outcome()
                == PaymentProviderOutcome.FAILED
                && providerResult.retryDecision()
                == PaymentRetryDecision.RETRYABLE;
    }
}