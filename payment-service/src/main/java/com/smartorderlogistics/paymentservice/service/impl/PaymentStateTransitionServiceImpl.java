package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.entity.PaymentStatus;
import com.smartorderlogistics.paymentservice.exception.InvalidPaymentStateTransitionException;
import com.smartorderlogistics.paymentservice.service.PaymentStateTransitionService;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
public class PaymentStateTransitionServiceImpl
        implements PaymentStateTransitionService {

    private static final Map<PaymentStatus, Set<PaymentStatus>>
            ALLOWED_TRANSITIONS =
            Map.of(
                    PaymentStatus.PENDING,
                    EnumSet.of(
                            PaymentStatus.PROCESSING,
                            PaymentStatus.CANCELLED
                    ),

                    PaymentStatus.PROCESSING,
                    EnumSet.of(
                            PaymentStatus.SUCCESS,
                            PaymentStatus.FAILED,
                            PaymentStatus.UNKNOWN
                    ),

                    PaymentStatus.UNKNOWN,
                    EnumSet.of(
                            PaymentStatus.SUCCESS,
                            PaymentStatus.FAILED
                    ),

                    PaymentStatus.SUCCESS,
                    EnumSet.noneOf(PaymentStatus.class),

                    PaymentStatus.FAILED,
                    EnumSet.noneOf(PaymentStatus.class),

                    PaymentStatus.CANCELLED,
                    EnumSet.noneOf(PaymentStatus.class)
            );

    @Override
    public void validateTransition(
            PaymentStatus currentStatus,
            PaymentStatus newStatus) {

        if (currentStatus == null) {

            throw new InvalidPaymentStateTransitionException(
                    "Current payment status cannot be null"
            );
        }

        if (newStatus == null) {

            throw new InvalidPaymentStateTransitionException(
                    "New payment status cannot be null"
            );
        }

        if (currentStatus == newStatus) {

            throw new InvalidPaymentStateTransitionException(
                    "Payment is already in status: "
                            + currentStatus
            );
        }

        Set<PaymentStatus> allowedStatuses =
                ALLOWED_TRANSITIONS.getOrDefault(
                        currentStatus,
                        EnumSet.noneOf(PaymentStatus.class)
                );

        if (!allowedStatuses.contains(newStatus)) {

            throw new InvalidPaymentStateTransitionException(
                    "Invalid payment state transition from "
                            + currentStatus
                            + " to "
                            + newStatus
            );
        }
    }
}