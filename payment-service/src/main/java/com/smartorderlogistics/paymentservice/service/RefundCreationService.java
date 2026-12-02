package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.dto.CreateRefundRequest;
import com.smartorderlogistics.paymentservice.dto.RefundPageResponse;
import com.smartorderlogistics.paymentservice.dto.RefundResponse;

import java.util.UUID;

public interface RefundCreationService {

    RefundResponse createRefund(
            UUID paymentId,
            CreateRefundRequest request
    );

    RefundResponse getRefund(
            UUID refundId
    );

    RefundPageResponse getRefunds(
            UUID paymentId,
            int page,
            int size
    );
}