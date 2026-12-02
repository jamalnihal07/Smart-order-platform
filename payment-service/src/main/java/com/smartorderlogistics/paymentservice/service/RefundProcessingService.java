package com.smartorderlogistics.paymentservice.service;

import com.smartorderlogistics.paymentservice.dto.RefundResponse;

import java.util.UUID;

public interface RefundProcessingService {

    RefundResponse processRefund(
            UUID refundId
    );
}