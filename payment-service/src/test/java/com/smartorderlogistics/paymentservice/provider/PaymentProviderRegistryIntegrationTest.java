package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@SpringBootTest
class PaymentProviderRegistryIntegrationTest {

    @Autowired
    private PaymentProviderRegistry paymentProviderRegistry;

    @Test
    void shouldResolveInternalProviderFromSpringContext() {

        PaymentProviderService provider =
                paymentProviderRegistry.getProvider(
                        PaymentProvider.INTERNAL
                );

        assertInstanceOf(
                InternalPaymentProvider.class,
                provider
        );

        assertEquals(
                PaymentProvider.INTERNAL,
                provider.getProvider()
        );
    }
}