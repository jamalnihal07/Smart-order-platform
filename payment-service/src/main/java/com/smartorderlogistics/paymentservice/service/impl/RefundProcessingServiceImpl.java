package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.dto.RefundResponse;
import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.entity.Refund;
import com.smartorderlogistics.paymentservice.exception.PaymentNotFoundException;
import com.smartorderlogistics.paymentservice.provider.PaymentRetryDecision;
import com.smartorderlogistics.paymentservice.provider.RefundProviderOutcome;
import com.smartorderlogistics.paymentservice.provider.RefundProviderRegistry;
import com.smartorderlogistics.paymentservice.provider.RefundProviderRequest;
import com.smartorderlogistics.paymentservice.provider.RefundProviderResult;
import com.smartorderlogistics.paymentservice.provider.RefundProviderService;
import com.smartorderlogistics.paymentservice.repository.PaymentRepository;
import com.smartorderlogistics.paymentservice.service.RefundProcessingService;
import com.smartorderlogistics.paymentservice.service.RefundProcessingTransactionService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class RefundProcessingServiceImpl
        implements RefundProcessingService {

    private final RefundProcessingTransactionService
            refundProcessingTransactionService;

    private final PaymentRepository paymentRepository;

    private final RefundProviderRegistry
            refundProviderRegistry;

    public RefundProcessingServiceImpl(
            RefundProcessingTransactionService
                    refundProcessingTransactionService,
            PaymentRepository paymentRepository,
            RefundProviderRegistry refundProviderRegistry) {

        this.refundProcessingTransactionService =
                refundProcessingTransactionService;

        this.paymentRepository =
                paymentRepository;

        this.refundProviderRegistry =
                refundProviderRegistry;
    }

    @Override
    public RefundResponse processRefund(
            UUID refundId) {

        Refund processingRefund =
                refundProcessingTransactionService
                        .startProcessing(refundId);

        Payment payment =
                paymentRepository
                        .findById(
                                processingRefund.getPaymentId()
                        )
                        .orElseThrow(() ->
                                new PaymentNotFoundException(
                                        "Payment not found: "
                                                + processingRefund
                                                .getPaymentId()
                                )
                        );

        RefundProviderService provider =
                refundProviderRegistry.getProvider(
                        payment.getProvider()
                );

        RefundProviderRequest providerRequest =
                new RefundProviderRequest(
                        processingRefund.getId(),
                        processingRefund.getPaymentId(),
                        processingRefund.getAmount(),
                        processingRefund.getCurrency(),
                        payment.getProviderPaymentId(),
                        processingRefund.getIdempotencyKey()
                );

        RefundProviderResult providerResult;

        try {

            providerResult =
                    provider.processRefund(
                            providerRequest
                    );

        } catch (Exception exception) {

            providerResult =
                    new RefundProviderResult(
                            RefundProviderOutcome.UNKNOWN,
                            PaymentRetryDecision.UNKNOWN_OUTCOME,
                            null,
                            "PROVIDER_ERROR",
                            "Refund provider outcome could not be confirmed"
                    );
        }

        Refund completedRefund =
                refundProcessingTransactionService
                        .completeProcessing(
                                refundId,
                                providerResult
                        );

        return toResponse(completedRefund);
    }

    private RefundResponse toResponse(
            Refund refund) {

        return new RefundResponse(
                refund.getId(),
                refund.getPaymentId(),
                refund.getAmount(),
                refund.getCurrency(),
                refund.getStatus(),
                refund.getProviderRefundId(),
                refund.getReason(),
                refund.getFailureCode(),
                refund.getFailureReason(),
                refund.getCreatedAt(),
                refund.getUpdatedAt()
        );
    }
}