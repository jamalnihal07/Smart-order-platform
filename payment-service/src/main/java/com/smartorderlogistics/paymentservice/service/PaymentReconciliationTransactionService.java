package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderStatusResult;

import java.util.UUID;

public interface PaymentReconciliationTransactionService {

    Payment completeReconciliation(
            UUID paymentId,
            PaymentProviderStatusResult providerResult
    );
}