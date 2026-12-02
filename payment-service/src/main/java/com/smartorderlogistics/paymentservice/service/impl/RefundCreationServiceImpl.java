package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.dto.CreateRefundRequest;
import com.smartorderlogistics.paymentservice.dto.RefundPageResponse;
import com.smartorderlogistics.paymentservice.dto.RefundResponse;
import com.smartorderlogistics.paymentservice.entity.Refund;
import com.smartorderlogistics.paymentservice.exception.IdempotencyKeyReuseException;
import com.smartorderlogistics.paymentservice.exception.RefundNotFoundException;
import com.smartorderlogistics.paymentservice.repository.RefundRepository;
import com.smartorderlogistics.paymentservice.service.RefundCreationService;
import com.smartorderlogistics.paymentservice.service.RefundCreationTransactionService;
import com.smartorderlogistics.paymentservice.service.RefundIdempotencyService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class RefundCreationServiceImpl
        implements RefundCreationService {

    private static final int MAX_PAGE_SIZE = 100;

    private final RefundRepository refundRepository;

    private final RefundCreationTransactionService
            refundCreationTransactionService;

    private final RefundIdempotencyService
            refundIdempotencyService;

    public RefundCreationServiceImpl(
            RefundRepository refundRepository,
            RefundCreationTransactionService
                    refundCreationTransactionService,
            RefundIdempotencyService
                    refundIdempotencyService) {

        this.refundRepository =
                refundRepository;

        this.refundCreationTransactionService =
                refundCreationTransactionService;

        this.refundIdempotencyService =
                refundIdempotencyService;
    }

    @Override
    public RefundResponse createRefund(
            UUID paymentId,
            CreateRefundRequest request) {

        String requestHash =
                refundIdempotencyService.generateRequestHash(
                        paymentId,
                        request
                );

        Refund existingRefund =
                refundRepository
                        .findByIdempotencyKey(
                                request.idempotencyKey()
                        )
                        .orElse(null);

        if (existingRefund != null) {

            refundIdempotencyService
                    .validateExistingRefund(
                            existingRefund,
                            paymentId,
                            request,
                            requestHash
                    );

            return toResponse(existingRefund);
        }

        Refund refund =
                refundCreationTransactionService.createRefund(
                        paymentId,
                        request.amount(),
                        request.reason(),
                        request.idempotencyKey(),
                        requestHash
                );

        return toResponse(refund);
    }

    @Override
    public RefundResponse getRefund(
            UUID refundId) {

        Refund refund =
                refundRepository.findById(refundId)
                        .orElseThrow(() ->
                                new RefundNotFoundException(
                                        "Refund not found: "
                                                + refundId
                                )
                        );

        return toResponse(refund);
    }

    @Override
    public RefundPageResponse getRefunds(
            UUID paymentId,
            int page,
            int size) {

        validatePagination(page, size);

        Pageable pageable =
                PageRequest.of(
                        page,
                        size,
                        Sort.by(
                                Sort.Direction.DESC,
                                "createdAt"
                        )
                );

        Page<Refund> refundPage =
                refundRepository.findByPaymentId(
                        paymentId,
                        pageable
                );

        return new RefundPageResponse(
                refundPage.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList(),
                refundPage.getNumber(),
                refundPage.getSize(),
                refundPage.getTotalElements(),
                refundPage.getTotalPages(),
                refundPage.isFirst(),
                refundPage.isLast()
        );
    }

    private void validatePagination(
            int page,
            int size) {

        if (page < 0) {

            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {

            throw new IllegalArgumentException(
                    "Page size must be between 1 and "
                            + MAX_PAGE_SIZE
            );
        }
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