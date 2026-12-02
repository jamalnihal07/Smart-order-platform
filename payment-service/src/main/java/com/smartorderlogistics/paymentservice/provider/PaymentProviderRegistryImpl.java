package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import com.smartorderlogistics.paymentservice.exception.PaymentException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class PaymentProviderRegistryImpl
        implements PaymentProviderRegistry {

    private final Map<PaymentProvider, PaymentProviderService>
            providers;

    public PaymentProviderRegistryImpl(
            List<PaymentProviderService> providerServices) {

        this.providers =
                new EnumMap<>(PaymentProvider.class);

        for (PaymentProviderService providerService
                : providerServices) {

            PaymentProvider provider =
                    providerService.getProvider();

            if (providers.containsKey(provider)) {

                throw new IllegalStateException(
                        "Duplicate payment provider implementation: "
                                + provider
                );
            }

            providers.put(
                    provider,
                    providerService
            );
        }
    }

    @Override
    public PaymentProviderService getProvider(
            PaymentProvider provider) {

        if (provider == null) {

            throw new PaymentException(
                    "Payment provider cannot be null"
            );
        }

        PaymentProviderService providerService =
                providers.get(provider);

        if (providerService == null) {

            throw new PaymentException(
                    "No payment provider implementation configured for: "
                            + provider
            );
        }

        return providerService;
    }
}