package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.dto.CreatePaymentRequest;
import com.smartorderlogistics.paymentservice.entity.Payment;
import com.smartorderlogistics.paymentservice.exception.IdempotencyKeyReuseException;
import com.smartorderlogistics.paymentservice.service.IdempotencyService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class IdempotencyServiceImpl implements IdempotencyService {

    @Override
    public String generateRequestHash(
            CreatePaymentRequest request) {

        String canonicalRequest =
                buildCanonicalRequest(
                        request.orderId().toString(),
                        request.amount(),
                        request.currency(),
                        request.paymentMethod().name()
                );

        return sha256(canonicalRequest);
    }

    @Override
    public void validateExistingPayment(
            Payment existingPayment,
            CreatePaymentRequest request,
            String requestHash) {

        String storedRequestHash =
                existingPayment.getRequestHash();

        if (storedRequestHash == null) {

            String existingPaymentHash =
                    buildExistingPaymentHash(existingPayment);

            if (!MessageDigest.isEqual(
                    existingPaymentHash.getBytes(StandardCharsets.UTF_8),
                    requestHash.getBytes(StandardCharsets.UTF_8))) {

                throw new IdempotencyKeyReuseException(
                        "Idempotency key has already been used with different payment data"
                );
            }

            return;
        }

        if (!MessageDigest.isEqual(
                storedRequestHash.getBytes(StandardCharsets.UTF_8),
                requestHash.getBytes(StandardCharsets.UTF_8))) {

            throw new IdempotencyKeyReuseException(
                    "Idempotency key has already been used with different payment data"
            );
        }
    }

    private String buildExistingPaymentHash(
            Payment payment) {

        String canonicalRequest =
                buildCanonicalRequest(
                        payment.getOrderId().toString(),
                        payment.getAmount(),
                        payment.getCurrency(),
                        payment.getPaymentMethod().name()
                );

        return sha256(canonicalRequest);
    }

    private String buildCanonicalRequest(
            String orderId,
            BigDecimal amount,
            String currency,
            String paymentMethod) {

        return orderId
                + "|"
                + amount.toPlainString()
                + "|"
                + currency
                + "|"
                + paymentMethod;
    }

    private String sha256(String value) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash =
                    digest.digest(
                            value.getBytes(
                                    StandardCharsets.UTF_8
                            )
                    );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is not available",
                    exception
            );
        }
    }
}