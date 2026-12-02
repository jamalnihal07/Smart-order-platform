package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;

public interface PaymentProviderRegistry {

    PaymentProviderService getProvider(
            PaymentProvider provider
    );
}