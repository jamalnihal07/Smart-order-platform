package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.dto.CreatePaymentRequest;
import com.smartorderlogistics.paymentservice.dto.PaymentPageResponse;
import com.smartorderlogistics.paymentservice.dto.PaymentResponse;
import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.entity.PaymentStatus;
import com.smartorderlogistics.paymentservice.exception.PaymentNotFoundException;
import com.smartorderlogistics.paymentservice.outbox.PaymentEventOutboxService;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderOutcome;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderRegistry;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderRequest;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderResult;
import com.smartorderlogistics.paymentservice.provider.PaymentProviderService;
import com.smartorderlogistics.paymentservice.provider.PaymentRetryDecision;
import com.smartorderlogistics.paymentservice.repository.PaymentRepository;
import com.smartorderlogistics.paymentservice.service.IdempotencyService;
import com.smartorderlogistics.paymentservice.service.PaymentCreationTransactionService;
import com.smartorderlogistics.paymentservice.service.PaymentProcessingTransactionService;
import com.smartorderlogistics.paymentservice.service.PaymentService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final int MAX_PAGE_SIZE = 100;

    private final PaymentRepository paymentRepository;

    private final IdempotencyService idempotencyService;

    private final PaymentCreationTransactionService
            paymentCreationTransactionService;

    private final PaymentProcessingTransactionService
            paymentProcessingTransactionService;

    private final PaymentProviderRegistry
            paymentProviderRegistry;
    
    

    public PaymentServiceImpl(
            PaymentRepository paymentRepository,
            IdempotencyService idempotencyService,
            PaymentCreationTransactionService
                    paymentCreationTransactionService,
            PaymentProcessingTransactionService
                    paymentProcessingTransactionService,
            PaymentProviderRegistry
                    paymentProviderRegistry) {

        this.paymentRepository = paymentRepository;
        this.idempotencyService = idempotencyService;
        this.paymentCreationTransactionService =
                paymentCreationTransactionService;
        this.paymentProcessingTransactionService =
                paymentProcessingTransactionService;
        this.paymentProviderRegistry =
                paymentProviderRegistry;
    }

    @Override
    public PaymentResponse createPayment(
            CreatePaymentRequest request) {

        String requestHash =
                idempotencyService.generateRequestHash(request);

        var existingPayment =
                paymentRepository.findByIdempotencyKey(
                        request.idempotencyKey()
                );

        if (existingPayment.isPresent()) {

            Payment payment = existingPayment.get();

            idempotencyService.validateExistingPayment(
                    payment,
                    request,
                    requestHash
            );

            return mapToResponse(payment);
        }

        try {

            Payment payment =
                    paymentCreationTransactionService.createPayment(
                            request,
                            requestHash
                    );

            return mapToResponse(payment);

        } catch (DataIntegrityViolationException exception) {

            Payment payment =
                    paymentRepository
                            .findByIdempotencyKey(
                                    request.idempotencyKey()
                            )
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Payment creation failed due to a concurrent request",
                                            exception
                                    )
                            );

            idempotencyService.validateExistingPayment(
                    payment,
                    request,
                    requestHash
            );

            return mapToResponse(payment);
        }
    }

    @Override
    public PaymentResponse processPayment(
            UUID paymentId) {

        Payment payment =
                paymentProcessingTransactionService
                        .startProcessing(paymentId);

        PaymentProviderService paymentProviderService =
                paymentProviderRegistry.getProvider(
                        payment.getProvider()
                );

        PaymentProviderRequest providerRequest =
                new PaymentProviderRequest(
                        payment.getId(),
                        payment.getAmount(),
                        payment.getCurrency(),
                        payment.getPaymentMethod()
                );

        PaymentProviderResult providerResult;

        try {

            providerResult =
                    paymentProviderService.processPayment(
                            providerRequest
                    );

        } catch (Exception exception) {

            providerResult =
                    new PaymentProviderResult(
                            PaymentProviderOutcome.UNKNOWN,
                            PaymentRetryDecision.UNKNOWN_OUTCOME,
                            null,
                            "PROVIDER_ERROR",
                            "Payment provider outcome could not be confirmed"
                    );
        }

        Payment completedPayment =
                paymentProcessingTransactionService
                        .completeProcessing(
                                paymentId,
                                providerResult
                        );

        return mapToResponse(completedPayment);
    }

    @Override
    public PaymentResponse getPayment(
            UUID paymentId) {

        Payment payment =
                paymentRepository.findById(paymentId)
                        .orElseThrow(() ->
                                new PaymentNotFoundException(
                                        "Payment not found: "
                                                + paymentId
                                )
                        );

        return mapToResponse(payment);
    }

    @Override
    public PaymentPageResponse getPayments(
            UUID orderId,
            String status,
            int page,
            int size) {

        validatePagination(page, size);

        PaymentStatus paymentStatus =
                parseStatus(status);

        Pageable pageable =
                PageRequest.of(
                        page,
                        size,
                        Sort.by(
                                Sort.Direction.DESC,
                                "createdAt"
                        )
                );

        Page<Payment> paymentPage;

        if (orderId != null && paymentStatus != null) {

            paymentPage =
                    paymentRepository.findByOrderIdAndStatus(
                            orderId,
                            paymentStatus,
                            pageable
                    );

        } else if (orderId != null) {

            paymentPage =
                    paymentRepository.findByOrderId(
                            orderId,
                            pageable
                    );

        } else if (paymentStatus != null) {

            paymentPage =
                    paymentRepository.findByStatus(
                            paymentStatus,
                            pageable
                    );

        } else {

            paymentPage =
                    paymentRepository.findAll(pageable);
        }

        List<PaymentResponse> responses =
                paymentPage.getContent()
                        .stream()
                        .map(this::mapToResponse)
                        .toList();

        return new PaymentPageResponse(
                responses,
                paymentPage.getNumber(),
                paymentPage.getSize(),
                paymentPage.getTotalElements(),
                paymentPage.getTotalPages(),
                paymentPage.isFirst(),
                paymentPage.isLast()
        );
    }

    private void validatePagination(
            int page,
            int size) {

        if (page < 0) {

            throw new IllegalArgumentException(
                    "Page must be greater than or equal to zero"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {

            throw new IllegalArgumentException(
                    "Page size must be between 1 and "
                            + MAX_PAGE_SIZE
            );
        }
    }

    private PaymentStatus parseStatus(
            String status) {

        if (status == null || status.isBlank()) {
            return null;
        }

        try {

            return PaymentStatus.valueOf(
                    status.trim().toUpperCase()
            );

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Invalid payment status: " + status
            );
        }
    }

    private PaymentResponse mapToResponse(
            Payment payment) {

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