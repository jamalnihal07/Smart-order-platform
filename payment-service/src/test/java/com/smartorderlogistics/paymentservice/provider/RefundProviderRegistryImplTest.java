package com.smartorderlogistics.paymentservice.provider;

import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import com.smartorderlogistics.paymentservice.exception.RefundException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RefundProviderRegistryImplTest {

    @Test
    void shouldReturnCorrectProvider() {

        RefundProviderService provider =
                new InternalRefundProvider();

        RefundProviderRegistryImpl registry =
                new RefundProviderRegistryImpl(
                        List.of(provider)
                );

        RefundProviderService result =
                registry.getProvider(
                        PaymentProvider.INTERNAL
                );

        assertEquals(
                provider,
                result
        );
    }

    @Test
    void shouldRejectNullProvider() {

        RefundProviderRegistryImpl registry =
                new RefundProviderRegistryImpl(
                        List.of(
                                new InternalRefundProvider()
                        )
                );

        assertThrows(
                RefundException.class,
                () -> registry.getProvider(null)
        );
    }

    @Test
    void shouldRejectMissingProvider() {

        RefundProviderRegistryImpl registry =
                new RefundProviderRegistryImpl(
                        List.of(
                                new InternalRefundProvider()
                        )
                );

        assertThrows(
                RefundException.class,
                () -> registry.getProvider(
                        PaymentProvider.STRIPE
                )
        );
    }

    @Test
    void shouldRejectDuplicateProvider() {

        InternalRefundProvider first =
                new InternalRefundProvider();

        InternalRefundProvider second =
                new InternalRefundProvider();

        assertThrows(
                IllegalStateException.class,
                () ->
                        new RefundProviderRegistryImpl(
                                List.of(first, second)
                        )
        );
    }

    @Test
    void shouldRejectProviderReturningNull() {

        RefundProviderService invalidProvider =
                new RefundProviderService() {

                    @Override
                    public PaymentProvider getProvider() {
                        return null;
                    }

                    @Override
                    public RefundProviderResult processRefund(
                            RefundProviderRequest request) {

                        return null;
                    }
                };

        assertThrows(
                IllegalStateException.class,
                () ->
                        new RefundProviderRegistryImpl(
                                List.of(invalidProvider)
                        )
        );
    }
}