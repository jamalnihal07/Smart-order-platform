package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.entity.Refund;
import com.smartorderlogistics.paymentservice.entity.RefundReason;

import java.math.BigDecimal;
import java.util.UUID;

public interface RefundCreationTransactionService {

    Refund createRefund(
            UUID paymentId,
            BigDecimal amount,
            RefundReason reason,
            String idempotencyKey,
            String requestHash
    );
}