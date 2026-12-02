package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.entity.Refund;
import com.smartorderlogistics.paymentservice.provider.RefundProviderResult;

import java.util.UUID;

public interface RefundReconciliationTransactionService {

    Refund completeReconciliation(
            UUID refundId,
            RefundProviderResult providerResult
    );
}