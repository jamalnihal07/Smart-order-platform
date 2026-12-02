package com.smartorderlogistics.paymentservice.provider;

import java.math.BigDecimal;
import java.util.UUID;

public record RefundProviderRequest(

        UUID refundId,

        UUID paymentId,

        BigDecimal amount,

        String currency,

        String providerPaymentId,

        String idempotencyKey
) {
}