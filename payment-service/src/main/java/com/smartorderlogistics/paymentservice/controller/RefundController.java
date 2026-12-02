package com.smartorderlogistics.paymentservice.controller;

import com.smartorderlogistics.paymentservice.dto.CreateRefundRequest;
import com.smartorderlogistics.paymentservice.dto.RefundResponse;
import com.smartorderlogistics.paymentservice.service.RefundCreationService;
import com.smartorderlogistics.paymentservice.service.RefundProcessingService;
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
@RequestMapping("/api/v1")
public class RefundController {

    private final RefundCreationService refundCreationService;

    private final RefundProcessingService refundProcessingService;

    public RefundController(
            RefundCreationService refundCreationService,
            RefundProcessingService refundProcessingService) {

        this.refundCreationService =
                refundCreationService;

        this.refundProcessingService =
                refundProcessingService;
    }

    @PostMapping("/payments/{paymentId}/refunds")
    public ResponseEntity<RefundResponse> createRefund(
            @PathVariable UUID paymentId,
            @Valid @RequestBody CreateRefundRequest request) {

        RefundResponse response =
                refundCreationService.createRefund(
                        paymentId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/refunds/{refundId}/process")
    public ResponseEntity<RefundResponse> processRefund(
            @PathVariable UUID refundId) {

        RefundResponse response =
                refundProcessingService.processRefund(
                        refundId
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/refunds/{refundId}")
    public ResponseEntity<RefundResponse> getRefund(
            @PathVariable UUID refundId) {

        RefundResponse response =
                refundCreationService.getRefund(
                        refundId
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/payments/{paymentId}/refunds")
    public ResponseEntity<?> getPaymentRefunds(
            @PathVariable UUID paymentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(
                refundCreationService.getRefunds(
                        paymentId,
                        page,
                        size
                )
        );
    }
}