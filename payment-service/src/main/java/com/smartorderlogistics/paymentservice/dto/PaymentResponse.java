package com.smartorderlogistics.paymentservice.dto;

import com.smartorderlogistics.paymentservice.entity.PaymentMethod;
import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import com.smartorderlogistics.paymentservice.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID orderId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        PaymentStatus status,
        PaymentProvider provider,
        String providerPaymentId,
        String failureCode,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
) {
}