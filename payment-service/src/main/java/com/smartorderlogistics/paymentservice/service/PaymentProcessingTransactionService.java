package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderResult;

import java.util.UUID;

public interface PaymentProcessingTransactionService {

    Payment startProcessing(UUID paymentId);

    Payment completeProcessing(
            UUID paymentId,
            PaymentProviderResult providerResult
    );
}