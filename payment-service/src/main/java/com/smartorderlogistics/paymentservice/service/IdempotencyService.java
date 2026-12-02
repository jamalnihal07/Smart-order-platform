package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.dto.CreatePaymentRequest;
import com.smartorderlogistics.paymentservice.entity.Payment;

public interface IdempotencyService {

    String generateRequestHash(CreatePaymentRequest request);

    void validateExistingPayment(
            Payment existingPayment,
            CreatePaymentRequest request,
            String requestHash
    );
}