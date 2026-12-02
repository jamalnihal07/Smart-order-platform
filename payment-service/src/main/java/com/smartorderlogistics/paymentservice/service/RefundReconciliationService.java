package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.dto.RefundResponse;

import java.util.UUID;

public interface RefundReconciliationService {

    RefundResponse reconcileRefund(
            UUID refundId
    );
}