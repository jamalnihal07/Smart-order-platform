package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import com.smartorderlogistics.paymentservice.exception.PaymentException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaymentProviderRegistryImplTest {

    @Test
    void shouldReturnCorrectProviderImplementation() {

        PaymentProviderService internalProvider =
                mock(PaymentProviderService.class);

        when(internalProvider.getProvider())
                .thenReturn(PaymentProvider.INTERNAL);

        PaymentProviderRegistryImpl registry =
                new PaymentProviderRegistryImpl(
                        List.of(internalProvider)
                );

        PaymentProviderService result =
                registry.getProvider(
                        PaymentProvider.INTERNAL
                );

        assertEquals(
                internalProvider,
                result
        );
    }

    @Test
    void shouldRejectDuplicateProviderImplementations() {

        PaymentProviderService firstProvider =
                mock(PaymentProviderService.class);

        PaymentProviderService secondProvider =
                mock(PaymentProviderService.class);

        when(firstProvider.getProvider())
                .thenReturn(PaymentProvider.INTERNAL);

        when(secondProvider.getProvider())
                .thenReturn(PaymentProvider.INTERNAL);

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () ->
                                new PaymentProviderRegistryImpl(
                                        List.of(
                                                firstProvider,
                                                secondProvider
                                        )
                                )
                );

        assertEquals(
                "Duplicate payment provider implementation: INTERNAL",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNullProvider() {

        PaymentProviderService internalProvider =
                mock(PaymentProviderService.class);

        when(internalProvider.getProvider())
                .thenReturn(PaymentProvider.INTERNAL);

        PaymentProviderRegistryImpl registry =
                new PaymentProviderRegistryImpl(
                        List.of(internalProvider)
                );

        PaymentException exception =
                assertThrows(
                        PaymentException.class,
                        () ->
                                registry.getProvider(null)
                );

        assertEquals(
                "Payment provider cannot be null",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectUnconfiguredProvider() {

        PaymentProviderService internalProvider =
                mock(PaymentProviderService.class);

        when(internalProvider.getProvider())
                .thenReturn(PaymentProvider.INTERNAL);

        PaymentProviderRegistryImpl registry =
                new PaymentProviderRegistryImpl(
                        List.of(internalProvider)
                );

        PaymentException exception =
                assertThrows(
                        PaymentException.class,
                        () ->
                                registry.getProvider(
                                        PaymentProvider.STRIPE
                                )
                );

        assertEquals(
                "No payment provider implementation configured for: STRIPE",
                exception.getMessage()
        );
    }
}