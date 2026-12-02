package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;

public interface RefundProviderRegistry {

    RefundProviderService getProvider(
            PaymentProvider provider
    );
}