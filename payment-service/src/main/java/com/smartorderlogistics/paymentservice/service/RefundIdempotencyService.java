package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.dto.CreateRefundRequest;
import com.smartorderlogistics.paymentservice.entity.Refund;

import java.util.UUID;

public interface RefundIdempotencyService {

    String generateRequestHash(
            UUID paymentId,
            CreateRefundRequest request
    );

    void validateExistingRefund(
            Refund existingRefund,
            UUID paymentId,
            CreateRefundRequest request,
            String requestHash
    );
}