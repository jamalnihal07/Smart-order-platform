package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class InternalPaymentProvider implements PaymentProviderService {

    @Override
    public PaymentProvider getProvider() {
        return PaymentProvider.INTERNAL;
    }

    @Override
    public PaymentProviderResult processPayment(
            PaymentProviderRequest request) {

        String providerPaymentId =
                "INTERNAL-" + UUID.randomUUID();

        return new PaymentProviderResult(
                PaymentProviderOutcome.SUCCESS,
                PaymentRetryDecision.NON_RETRYABLE,
                providerPaymentId,
                null,
                null
        );
    }

    @Override
    public PaymentProviderStatusResult getPaymentStatus(
            String providerPaymentId) {

        if (providerPaymentId == null
                || providerPaymentId.isBlank()) {

            return PaymentProviderStatusResult.unknown(
                    "INVALID_PROVIDER_PAYMENT_ID",
                    "Provider payment ID is missing."
            );
        }

        /*
         * The internal provider is deterministic for now.
         *
         * A real provider adapter such as Stripe or Razorpay
         * would call the provider's payment-status API here.
         */
        return PaymentProviderStatusResult.success(
                providerPaymentId
        );
    }
}