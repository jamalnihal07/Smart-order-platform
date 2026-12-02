package com.smartorderlogistics.paymentservice.controller;

import com.smartorderlogistics.paymentservice.dto.CreatePaymentRequest;

import com.smartorderlogistics.paymentservice.dto.PaymentPageResponse;
import com.smartorderlogistics.paymentservice.dto.PaymentResponse;
import com.smartorderlogistics.paymentservice.service.PaymentReconciliationService;
import com.smartorderlogistics.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentReconciliationService paymentReconciliationService;

    public PaymentController( 
            PaymentService paymentService,PaymentReconciliationService paymentReconciliationService) {

        this.paymentService = paymentService;
        this.paymentReconciliationService = paymentReconciliationService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody CreatePaymentRequest request) {

        PaymentResponse response =
                paymentService.createPayment(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPayment(
            @PathVariable UUID paymentId) {

        PaymentResponse response =
                paymentService.getPayment(paymentId);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<PaymentPageResponse> getPayments(
            @RequestParam(required = false) UUID orderId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        PaymentPageResponse response =
                paymentService.getPayments(
                        orderId,
                        status,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }
    @PostMapping("/{paymentId}/reconcile")
    public ResponseEntity<PaymentResponse> reconcilePayment(
            @PathVariable UUID paymentId) {

        return ResponseEntity.ok(
                paymentReconciliationService.reconcilePayment(paymentId)
        );
    }
}