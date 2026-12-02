package com.smartorderlogistics.orderservice.service.pricing;

import com.smartorderlogistics.orderservice.exception.ProductPricingUnavailableException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class UnavailableProductPriceProvider implements ProductPriceProvider {

    @Override
    public BigDecimal getCurrentPrice(UUID productId) {
        throw new ProductPricingUnavailableException(productId);
    }
}