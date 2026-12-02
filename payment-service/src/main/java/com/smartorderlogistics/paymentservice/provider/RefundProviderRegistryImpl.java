package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import com.smartorderlogistics.paymentservice.exception.RefundException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class RefundProviderRegistryImpl
        implements RefundProviderRegistry {

    private final Map<PaymentProvider, RefundProviderService>
            providers;

    public RefundProviderRegistryImpl(
            List<RefundProviderService> providerServices) {

        this.providers =
                new EnumMap<>(PaymentProvider.class);

        for (RefundProviderService providerService
                : providerServices) {

            PaymentProvider provider =
                    providerService.getProvider();

            if (provider == null) {

                throw new IllegalStateException(
                        "Refund provider implementation "
                                + "returned null provider"
                );
            }

            if (providers.containsKey(provider)) {

                throw new IllegalStateException(
                        "Duplicate refund provider implementation: "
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
    public RefundProviderService getProvider(
            PaymentProvider provider) {

        if (provider == null) {

            throw new RefundException(
                    "Refund provider cannot be null"
            );
        }

        RefundProviderService providerService =
                providers.get(provider);

        if (providerService == null) {

            throw new RefundException(
                    "No refund provider implementation "
                            + "configured for: "
                            + provider
            );
        }

        return providerService;
    }
}