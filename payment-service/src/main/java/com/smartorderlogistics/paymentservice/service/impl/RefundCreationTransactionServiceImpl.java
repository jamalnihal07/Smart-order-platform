package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.entity.PaymentStatus;
import com.smartorderlogistics.paymentservice.entity.Refund;
import com.smartorderlogistics.paymentservice.entity.RefundReason;
import com.smartorderlogistics.paymentservice.entity.RefundStatus;
import com.smartorderlogistics.paymentservice.exception.PaymentNotFoundException;
import com.smartorderlogistics.paymentservice.exception.RefundAmountExceededException;
import com.smartorderlogistics.paymentservice.exception.RefundException;
import com.smartorderlogistics.paymentservice.repository.PaymentRepository;
import com.smartorderlogistics.paymentservice.repository.RefundRepository;
import com.smartorderlogistics.paymentservice.service.RefundCreationTransactionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class RefundCreationTransactionServiceImpl
        implements RefundCreationTransactionService {

    private final PaymentRepository paymentRepository;
    private final RefundRepository refundRepository;

    public RefundCreationTransactionServiceImpl(
            PaymentRepository paymentRepository,
            RefundRepository refundRepository) {

        this.paymentRepository = paymentRepository;
        this.refundRepository = refundRepository;
    }

    @Override
    @Transactional
    public Refund createRefund(
            UUID paymentId,
            BigDecimal amount,
            RefundReason reason,
            String idempotencyKey,
            String requestHash) {

        Payment payment =
                paymentRepository.findByIdForUpdate(paymentId)
                        .orElseThrow(() ->
                                new PaymentNotFoundException(
                                        "Payment not found: "
                                                + paymentId
                                )
                        );

        validatePaymentEligibility(payment);

        BigDecimal successfulRefundAmount =
                refundRepository
                        .sumAmountByPaymentIdAndStatus(
                                paymentId,
                                RefundStatus.SUCCESS
                        );

        BigDecimal remainingRefundableAmount =
                payment.getAmount()
                        .subtract(successfulRefundAmount);

        if (amount.compareTo(
                remainingRefundableAmount) > 0) {

            throw new RefundAmountExceededException(
                    "Refund amount exceeds the remaining "
                            + "refundable amount. "
                            + "Remaining refundable amount: "
                            + remainingRefundableAmount
            );
        }

        Refund refund = new Refund();

        refund.setPaymentId(paymentId);
        refund.setAmount(amount);
        refund.setCurrency(payment.getCurrency());
        refund.setStatus(RefundStatus.PENDING);
        refund.setReason(reason);
        refund.setIdempotencyKey(idempotencyKey);
        refund.setRequestHash(requestHash);

        return refundRepository.save(refund);
    }

    private void validatePaymentEligibility(
            Payment payment) {

        if (payment.getStatus() != PaymentStatus.SUCCESS) {

            throw new RefundException(
                    "Payment is not eligible for refund. "
                            + "Current status: "
                            + payment.getStatus()
            );
        }
    }
}