package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class InternalRefundProvider
        implements RefundProviderService {

    @Override
    public PaymentProvider getProvider() {

        return PaymentProvider.INTERNAL;
    }

    @Override
    public RefundProviderResult processRefund(
            RefundProviderRequest request) {

        String providerRefundId =
                "INTERNAL-REFUND-" + UUID.randomUUID();

        return new RefundProviderResult(
                RefundProviderOutcome.SUCCESS,
                PaymentRetryDecision.NON_RETRYABLE,
                providerRefundId,
                null,
                null
        );
    }
}