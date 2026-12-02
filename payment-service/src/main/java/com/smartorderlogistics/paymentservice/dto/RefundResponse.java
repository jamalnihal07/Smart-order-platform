package com.smartorderlogistics.paymentservice.dto;

import com.smartorderlogistics.paymentservice.entity.RefundReason;
import com.smartorderlogistics.paymentservice.entity.RefundStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RefundResponse(

        UUID id,

        UUID paymentId,

        BigDecimal amount,

        String currency,

        RefundStatus status,

        String providerRefundId,

        RefundReason reason,

        String failureCode,

        String failureReason,

        Instant createdAt,

        Instant updatedAt
) {
}