package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.dto.CreatePaymentRequest;
import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.entity.PaymentProvider;
import com.smartorderlogistics.paymentservice.entity.PaymentStatus;
import com.smartorderlogistics.paymentservice.repository.PaymentRepository;
import com.smartorderlogistics.paymentservice.service.PaymentCreationTransactionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentCreationTransactionServiceImpl
        implements PaymentCreationTransactionService {

    private final PaymentRepository paymentRepository;

    public PaymentCreationTransactionServiceImpl(
            PaymentRepository paymentRepository) {

        this.paymentRepository = paymentRepository;
    }

    @Override
    @Transactional
    public Payment createPayment(
            CreatePaymentRequest request,
            String requestHash) {

        Payment payment = new Payment();

        payment.setOrderId(request.orderId());
        payment.setAmount(request.amount());
        payment.setCurrency(request.currency());
        payment.setPaymentMethod(request.paymentMethod());

        payment.setStatus(PaymentStatus.PENDING);
        payment.setProvider(PaymentProvider.INTERNAL);

        payment.setIdempotencyKey(
                request.idempotencyKey()
        );

        payment.setRequestHash(requestHash);

        return paymentRepository.save(payment);
    }
}