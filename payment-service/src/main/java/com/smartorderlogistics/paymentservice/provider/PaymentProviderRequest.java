package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentMethod;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentProviderRequest(
        UUID paymentId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod
) {
}