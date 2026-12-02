package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.dto.CreatePaymentRequest;
import com.smartorderlogistics.paymentservice.dto.PaymentPageResponse;
import com.smartorderlogistics.paymentservice.dto.PaymentResponse;

import java.util.UUID;

public interface PaymentService {

    PaymentResponse createPayment(
            CreatePaymentRequest request
    );

    PaymentResponse processPayment(
            UUID paymentId
    );

    PaymentResponse getPayment(
            UUID paymentId
    );

    PaymentPageResponse getPayments(
            UUID orderId,
            String status,
            int page,
            int size
    );
}