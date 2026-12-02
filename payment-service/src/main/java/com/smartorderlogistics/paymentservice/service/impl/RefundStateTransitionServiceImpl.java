package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.entity.RefundStatus;
import com.smartorderlogistics.paymentservice.exception.RefundException;
import com.smartorderlogistics.paymentservice.service.RefundStateTransitionService;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
public class RefundStateTransitionServiceImpl
        implements RefundStateTransitionService {

    private static final Map<RefundStatus, Set<RefundStatus>>
            ALLOWED_TRANSITIONS =
            Map.of(
                    RefundStatus.PENDING,
                    EnumSet.of(
                            RefundStatus.PROCESSING
                    ),

                    RefundStatus.PROCESSING,
                    EnumSet.of(
                            RefundStatus.SUCCESS,
                            RefundStatus.FAILED,
                            RefundStatus.UNKNOWN
                    ),

                    RefundStatus.UNKNOWN,
                    EnumSet.of(
                            RefundStatus.SUCCESS,
                            RefundStatus.FAILED
                    ),

                    RefundStatus.SUCCESS,
                    EnumSet.noneOf(RefundStatus.class),

                    RefundStatus.FAILED,
                    EnumSet.noneOf(RefundStatus.class)
            );

    @Override
    public void validateTransition(
            RefundStatus currentStatus,
            RefundStatus newStatus) {

        if (currentStatus == null) {

            throw new RefundException(
                    "Current refund status cannot be null"
            );
        }

        if (newStatus == null) {

            throw new RefundException(
                    "New refund status cannot be null"
            );
        }

        if (currentStatus == newStatus) {

            throw new RefundException(
                    "Refund is already in status: "
                            + currentStatus
            );
        }

        Set<RefundStatus> allowedStatuses =
                ALLOWED_TRANSITIONS.getOrDefault(
                        currentStatus,
                        EnumSet.noneOf(RefundStatus.class)
                );

        if (!allowedStatuses.contains(newStatus)) {

            throw new RefundException(
                    "Invalid refund state transition from "
                            + currentStatus
                            + " to "
                            + newStatus
            );
        }
    }
}