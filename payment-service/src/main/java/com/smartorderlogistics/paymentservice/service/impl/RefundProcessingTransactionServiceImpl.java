package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.entity.Refund;
import com.smartorderlogistics.paymentservice.entity.RefundStatus;
import com.smartorderlogistics.paymentservice.exception.RefundNotFoundException;
import com.smartorderlogistics.paymentservice.provider.RefundProviderOutcome;
import com.smartorderlogistics.paymentservice.provider.RefundProviderResult;
import com.smartorderlogistics.paymentservice.repository.RefundRepository;
import com.smartorderlogistics.paymentservice.service.RefundProcessingTransactionService;
import com.smartorderlogistics.paymentservice.service.RefundStateTransitionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RefundProcessingTransactionServiceImpl
        implements RefundProcessingTransactionService {

    private final RefundRepository refundRepository;

    private final RefundStateTransitionService
            refundStateTransitionService;

    public RefundProcessingTransactionServiceImpl(
            RefundRepository refundRepository,
            RefundStateTransitionService
                    refundStateTransitionService) {

        this.refundRepository = refundRepository;
        this.refundStateTransitionService =
                refundStateTransitionService;
    }

    @Override
    @Transactional
    public Refund startProcessing(UUID refundId) {

        Refund refund =
                refundRepository.findById(refundId)
                        .orElseThrow(() ->
                                new RefundNotFoundException(
                                        "Refund not found: "
                                                + refundId
                                )
                        );

        refundStateTransitionService.validateTransition(
                refund.getStatus(),
                RefundStatus.PROCESSING
        );

        refund.setStatus(
                RefundStatus.PROCESSING
        );

        return refundRepository.save(refund);
    }

    @Override
    @Transactional
    public Refund completeProcessing(
            UUID refundId,
            RefundProviderResult providerResult) {

        Refund refund =
                refundRepository.findById(refundId)
                        .orElseThrow(() ->
                                new RefundNotFoundException(
                                        "Refund not found: "
                                                + refundId
                                )
                        );

        RefundStatus targetStatus =
                mapOutcomeToStatus(
                        providerResult.outcome()
                );

        refundStateTransitionService.validateTransition(
                refund.getStatus(),
                targetStatus
        );

        refund.setStatus(targetStatus);

        refund.setProviderRefundId(
                providerResult.providerRefundId()
        );

        refund.setFailureCode(
                providerResult.failureCode()
        );

        refund.setFailureReason(
                providerResult.failureReason()
        );

        return refundRepository.save(refund);
    }

    private RefundStatus mapOutcomeToStatus(
            RefundProviderOutcome outcome) {

        return switch (outcome) {

            case SUCCESS ->
                    RefundStatus.SUCCESS;

            case FAILED ->
                    RefundStatus.FAILED;

            case UNKNOWN ->
                    RefundStatus.UNKNOWN;
        };
    }
}