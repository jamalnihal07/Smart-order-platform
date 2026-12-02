package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.dto.CreatePaymentRequest;
import com.smartorderlogistics.paymentservice.entity.Payment;

public interface PaymentCreationTransactionService {

    Payment createPayment(
            CreatePaymentRequest request,
            String requestHash
    );
}