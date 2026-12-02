package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;

public interface RefundProviderService {

    PaymentProvider getProvider();

    RefundProviderResult processRefund(
            RefundProviderRequest request
    );
}