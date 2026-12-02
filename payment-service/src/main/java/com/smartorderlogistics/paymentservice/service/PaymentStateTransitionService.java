package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.entity.PaymentStatus;

public interface PaymentStateTransitionService {

    void validateTransition(
            PaymentStatus currentStatus,
            PaymentStatus newStatus
    );
}