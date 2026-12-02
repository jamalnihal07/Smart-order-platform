package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.entity.PaymentStatus;
import com.smartorderlogistics.paymentservice.exception.PaymentNotFoundException;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderOutcome;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderStatusResult;
import com.smartorderlogistics.paymentservice.repository.PaymentRepository;
import com.smartorderlogistics.paymentservice.service.PaymentReconciliationTransactionService;
import com.smartorderlogistics.paymentservice.service.PaymentStateTransitionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentReconciliationTransactionServiceImpl
        implements PaymentReconciliationTransactionService {

    private final PaymentRepository paymentRepository;
    private final PaymentStateTransitionService stateTransitionService;

    public PaymentReconciliationTransactionServiceImpl(
            PaymentRepository paymentRepository,
            PaymentStateTransitionService stateTransitionService) {

        this.paymentRepository = paymentRepository;
        this.stateTransitionService = stateTransitionService;
    }

    @Override
    @Transactional
    public Payment completeReconciliation(
            UUID paymentId,
            PaymentProviderStatusResult providerResult) {

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() ->
                        new PaymentNotFoundException(paymentId.toString()));

        PaymentStatus currentStatus = payment.getStatus();

        /*
         * Reconciliation is idempotent.
         *
         * Once a payment reaches a terminal state, reconciliation
         * must never move it to another state.
         */
        if (isFinalState(currentStatus)) {
            return payment;
        }

        PaymentStatus targetStatus =
                mapOutcomeToStatus(providerResult.outcome());

        /*
         * The provider still cannot determine the final outcome.
         *
         * We must not convert this into FAILED.
         */
        if (targetStatus == PaymentStatus.UNKNOWN) {

            if (currentStatus == PaymentStatus.UNKNOWN) {

                payment.setFailureCode(
                        providerResult.failureCode()
                );

                payment.setFailureReason(
                        providerResult.failureReason()
                );

                return paymentRepository.save(payment);
            }

            /*
             * PROCESSING + UNKNOWN remains PROCESSING.
             *
             * We do not have enough information to finalize
             * the financial operation.
             */
            return payment;
        }

        stateTransitionService.validateTransition(
                currentStatus,
                targetStatus
        );

        payment.setStatus(targetStatus);

        if (providerResult.providerPaymentId() != null
                && !providerResult.providerPaymentId().isBlank()) {

            payment.setProviderPaymentId(
                    providerResult.providerPaymentId()
            );
        }

        if (targetStatus == PaymentStatus.SUCCESS) {

            /*
             * A successful reconciliation means that any old
             * failure information is no longer relevant.
             */
            payment.setFailureCode(null);
            payment.setFailureReason(null);

        } else if (targetStatus == PaymentStatus.FAILED) {

            payment.setFailureCode(
                    providerResult.failureCode()
            );

            payment.setFailureReason(
                    providerResult.failureReason()
            );
        }

        return paymentRepository.save(payment);
    }

    private PaymentStatus mapOutcomeToStatus(
            PaymentProviderOutcome outcome) {

        return switch (outcome) {
            case SUCCESS -> PaymentStatus.SUCCESS;
            case FAILED -> PaymentStatus.FAILED;
            case UNKNOWN -> PaymentStatus.UNKNOWN;
        };
    }

    private boolean isFinalState(PaymentStatus status) {

        return status == PaymentStatus.SUCCESS
                || status == PaymentStatus.FAILED
                || status == PaymentStatus.CANCELLED;
    }
}