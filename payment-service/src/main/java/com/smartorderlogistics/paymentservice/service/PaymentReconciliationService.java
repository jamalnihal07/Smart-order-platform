package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.dto.PaymentResponse;

import java.util.UUID;

public interface PaymentReconciliationService {

    PaymentResponse reconcilePayment(UUID paymentId);
}