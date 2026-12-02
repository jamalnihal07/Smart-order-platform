package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class InternalRefundProviderTest {

    @Test
    void shouldProcessRefundSuccessfully() {

        InternalRefundProvider provider =
                new InternalRefundProvider();

        RefundProviderRequest request =
                new RefundProviderRequest(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        new BigDecimal("250.00"),
                        "INR",
                        "INTERNAL-PAYMENT-123",
                        "refund-idempotency-key-123"
                );

        RefundProviderResult result =
                provider.processRefund(request);

        assertEquals(
                PaymentProvider.INTERNAL,
                provider.getProvider()
        );

        assertEquals(
                RefundProviderOutcome.SUCCESS,
                result.outcome()
        );

        assertEquals(
                PaymentRetryDecision.NON_RETRYABLE,
                result.retryDecision()
        );

        assertNotNull(
                result.providerRefundId()
        );
    }
}