package com.smartorderlogistics.orderservice.service.pricing;

import java.math.BigDecimal;
import java.util.UUID;

public interface ProductPriceProvider {

    BigDecimal getCurrentPrice(UUID productId);
}