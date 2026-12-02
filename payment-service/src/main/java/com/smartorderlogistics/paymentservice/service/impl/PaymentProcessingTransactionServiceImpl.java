package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.entity.PaymentStatus;
import com.smartorderlogistics.paymentservice.exception.PaymentNotFoundException;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderOutcome;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderResult;
import com.smartorderlogistics.paymentservice.repository.PaymentRepository;
import com.smartorderlogistics.paymentservice.service.PaymentProcessingTransactionService;
import com.smartorderlogistics.paymentservice.service.PaymentStateTransitionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentProcessingTransactionServiceImpl
        implements PaymentProcessingTransactionService {

    private final PaymentRepository paymentRepository;
    private final PaymentStateTransitionService
            paymentStateTransitionService;

    public PaymentProcessingTransactionServiceImpl(
            PaymentRepository paymentRepository,
            PaymentStateTransitionService
                    paymentStateTransitionService) {

        this.paymentRepository = paymentRepository;
        this.paymentStateTransitionService =
                paymentStateTransitionService;
    }

    @Override
    @Transactional
    public Payment startProcessing(
            UUID paymentId) {

        Payment payment =
                paymentRepository.findById(paymentId)
                        .orElseThrow(() ->
                                new PaymentNotFoundException(
                                        "Payment not found: "
                                                + paymentId
                                )
                        );

        paymentStateTransitionService.validateTransition(
                payment.getStatus(),
                PaymentStatus.PROCESSING
        );

        payment.setStatus(PaymentStatus.PROCESSING);

        return paymentRepository.save(payment);
    }

    @Override
    @Transactional
    public Payment completeProcessing(
            UUID paymentId,
            PaymentProviderResult providerResult) {

        Payment payment =
                paymentRepository.findById(paymentId)
                        .orElseThrow(() ->
                                new PaymentNotFoundException(
                                        "Payment not found: "
                                                + paymentId
                                )
                        );

        PaymentStatus targetStatus =
                mapOutcomeToStatus(
                        providerResult.outcome()
                );

        paymentStateTransitionService.validateTransition(
                payment.getStatus(),
                targetStatus
        );

        payment.setStatus(targetStatus);

        payment.setProviderPaymentId(
                providerResult.providerPaymentId()
        );

        payment.setFailureCode(
                providerResult.failureCode()
        );

        payment.setFailureReason(
                providerResult.failureReason()
        );

        return paymentRepository.save(payment);
    }

    private PaymentStatus mapOutcomeToStatus(
            PaymentProviderOutcome outcome) {

        return switch (outcome) {

            case SUCCESS ->
                    PaymentStatus.SUCCESS;

            case FAILED ->
                    PaymentStatus.FAILED;

            case UNKNOWN ->
                    PaymentStatus.UNKNOWN;
        };
    }
}