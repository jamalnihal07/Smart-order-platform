package com.smartorderlogistics.paymentservice.dto;

import com.smartorderlogistics.paymentservice.entity.RefundReason;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateRefundRequest(

        @NotNull(message = "Amount is required")
        @DecimalMin(
                value = "0.0001",
                message = "Refund amount must be greater than zero"
        )
        BigDecimal amount,

        @NotNull(message = "Refund reason is required")
        RefundReason reason,

        @NotBlank(message = "Idempotency key is required")
        @Size(
                max = 255,
                message = "Idempotency key must not exceed 255 characters"
        )
        String idempotencyKey
) {
}