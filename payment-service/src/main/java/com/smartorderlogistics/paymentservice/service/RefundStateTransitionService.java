package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.entity.RefundStatus;

public interface RefundStateTransitionService {

    void validateTransition(
            RefundStatus currentStatus,
            RefundStatus newStatus
    );
}