package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.dto.PaymentResponse;
import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.entity.PaymentStatus;
import com.smartorderlogistics.paymentservice.exception.PaymentNotFoundException;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderRegistry;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderService;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderStatusResult;
import com.smartorderlogistics.paymentservice.repository.PaymentRepository;
import com.smartorderlogistics.paymentservice.service.PaymentReconciliationService;
import com.smartorderlogistics.paymentservice.service.PaymentReconciliationTransactionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PaymentReconciliationServiceImpl
        implements PaymentReconciliationService {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentReconciliationServiceImpl.class);

    private final PaymentRepository paymentRepository;
    private final PaymentProviderRegistry providerRegistry;
    private final PaymentReconciliationTransactionService
            reconciliationTransactionService;

    public PaymentReconciliationServiceImpl(
            PaymentRepository paymentRepository,
            PaymentProviderRegistry providerRegistry,
            PaymentReconciliationTransactionService
                    reconciliationTransactionService) {

        this.paymentRepository = paymentRepository;
        this.providerRegistry = providerRegistry;
        this.reconciliationTransactionService =
                reconciliationTransactionService;
    }

    @Override
    public PaymentResponse reconcilePayment(UUID paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new PaymentNotFoundException(paymentId.toString()));

        log.info(
                "Starting payment reconciliation: paymentId={}, status={}, provider={}, providerPaymentId={}",
                payment.getId(),
                payment.getStatus(),
                payment.getProvider(),
                payment.getProviderPaymentId()
        );

        /*
         * Final payment states must never be reprocessed.
         */
        if (isFinalState(payment.getStatus())) {

            log.info(
                    "Payment already finalized; reconciliation skipped: paymentId={}, status={}",
                    paymentId,
                    payment.getStatus()
            );

            return toResponse(payment);
        }

        /*
         * A provider status inquiry cannot be performed without
         * the provider-side payment identifier.
         */
        if (payment.getProviderPaymentId() == null
                || payment.getProviderPaymentId().isBlank()) {

            log.warn(
                    "Payment cannot be reconciled because provider payment ID is missing: paymentId={}",
                    paymentId
            );

            return toResponse(payment);
        }

        PaymentProviderService provider =
                providerRegistry.getProvider(payment.getProvider());

        /*
         * IMPORTANT:
         *
         * This method intentionally does not use @Transactional.
         *
         * The external provider call therefore happens outside
         * the database transaction.
         */
        PaymentProviderStatusResult providerResult =
                provider.getPaymentStatus(
                        payment.getProviderPaymentId()
                );

        log.info(
                "Provider reconciliation result received: paymentId={}, outcome={}, providerPaymentId={}",
                paymentId,
                providerResult.outcome(),
                providerResult.providerPaymentId()
        );

        Payment reconciledPayment =
                reconciliationTransactionService.completeReconciliation(
                        paymentId,
                        providerResult
                );

        log.info(
                "Payment reconciliation completed: paymentId={}, finalStatus={}",
                paymentId,
                reconciledPayment.getStatus()
        );

        return toResponse(reconciledPayment);
    }

    private boolean isFinalState(PaymentStatus status) {

        return status == PaymentStatus.SUCCESS
                || status == PaymentStatus.FAILED
                || status == PaymentStatus.CANCELLED;
    }

    private PaymentResponse toResponse(Payment payment) {

        return new PaymentResponse(
                payment.getId(),
                payment.getOrderId(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getProvider(),
                payment.getProviderPaymentId(),
                payment.getFailureCode(),
                payment.getFailureReason(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}