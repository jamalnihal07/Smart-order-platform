package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;

public interface PaymentProviderService {

    PaymentProvider getProvider();

    PaymentProviderResult processPayment(
            PaymentProviderRequest request
    );

    PaymentProviderStatusResult getPaymentStatus(
            String providerPaymentId
    );
}