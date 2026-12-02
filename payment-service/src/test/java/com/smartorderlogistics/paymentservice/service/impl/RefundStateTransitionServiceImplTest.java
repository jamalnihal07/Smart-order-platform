package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.entity.RefundStatus;
import com.smartorderlogistics.paymentservice.exception.RefundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RefundStateTransitionServiceImplTest {

    private RefundStateTransitionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new RefundStateTransitionServiceImpl();
    }

    @Test
    void shouldAllowPendingToProcessing() {

        assertDoesNotThrow(() ->
                service.validateTransition(
                        RefundStatus.PENDING,
                        RefundStatus.PROCESSING
                )
        );
    }

    @Test
    void shouldAllowProcessingToSuccess() {

        assertDoesNotThrow(() ->
                service.validateTransition(
                        RefundStatus.PROCESSING,
                        RefundStatus.SUCCESS
                )
        );
    }

    @Test
    void shouldAllowProcessingToFailed() {

        assertDoesNotThrow(() ->
                service.validateTransition(
                        RefundStatus.PROCESSING,
                        RefundStatus.FAILED
                )
        );
    }

    @Test
    void shouldAllowProcessingToUnknown() {

        assertDoesNotThrow(() ->
                service.validateTransition(
                        RefundStatus.PROCESSING,
                        RefundStatus.UNKNOWN
                )
        );
    }

    @Test
    void shouldAllowUnknownToSuccess() {

        assertDoesNotThrow(() ->
                service.validateTransition(
                        RefundStatus.UNKNOWN,
                        RefundStatus.SUCCESS
                )
        );
    }

    @Test
    void shouldAllowUnknownToFailed() {

        assertDoesNotThrow(() ->
                service.validateTransition(
                        RefundStatus.UNKNOWN,
                        RefundStatus.FAILED
                )
        );
    }

    @Test
    void shouldRejectPendingToSuccess() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.PENDING,
                        RefundStatus.SUCCESS
                )
        );
    }

    @Test
    void shouldRejectPendingToFailed() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.PENDING,
                        RefundStatus.FAILED
                )
        );
    }

    @Test
    void shouldRejectProcessingToPending() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.PROCESSING,
                        RefundStatus.PENDING
                )
        );
    }

    @Test
    void shouldRejectUnknownToProcessing() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.UNKNOWN,
                        RefundStatus.PROCESSING
                )
        );
    }

    @Test
    void shouldRejectSuccessToProcessing() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.SUCCESS,
                        RefundStatus.PROCESSING
                )
        );
    }

    @Test
    void shouldRejectSuccessToFailed() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.SUCCESS,
                        RefundStatus.FAILED
                )
        );
    }

    @Test
    void shouldRejectFailedToSuccess() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.FAILED,
                        RefundStatus.SUCCESS
                )
        );
    }

    @Test
    void shouldRejectSameStatusTransition() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.PROCESSING,
                        RefundStatus.PROCESSING
                )
        );
    }

    @Test
    void shouldRejectNullCurrentStatus() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        null,
                        RefundStatus.PROCESSING
                )
        );
    }

    @Test
    void shouldRejectNullNewStatus() {

        assertThrows(
                RefundException.class,
                () -> service.validateTransition(
                        RefundStatus.PENDING,
                        null
                )
        );
    }
}