package com.smartorderlogistics.paymentservice.service.impl;

import com.smartorderlogistics.paymentservice.dto.CreateRefundRequest;
import com.smartorderlogistics.paymentservice.entity.Refund;
import com.smartorderlogistics.paymentservice.exception.IdempotencyKeyReuseException;
import com.smartorderlogistics.paymentservice.service.RefundIdempotencyService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class RefundIdempotencyServiceImpl
        implements RefundIdempotencyService {

    @Override
    public String generateRequestHash(
            UUID paymentId,
            CreateRefundRequest request) {

        String canonicalRequest =
                buildCanonicalRequest(
                        paymentId.toString(),
                        request.amount(),
                        request.reason().name()
                );

        return sha256(canonicalRequest);
    }

    @Override
    public void validateExistingRefund(
            Refund existingRefund,
            UUID paymentId,
            CreateRefundRequest request,
            String requestHash) {

        String storedRequestHash =
                existingRefund.getRequestHash();

        if (storedRequestHash == null) {

            String existingRefundHash =
                    buildExistingRefundHash(existingRefund);

            if (!MessageDigest.isEqual(
                    existingRefundHash.getBytes(
                            StandardCharsets.UTF_8
                    ),
                    requestHash.getBytes(
                            StandardCharsets.UTF_8
                    ))) {

                throw new IdempotencyKeyReuseException(
                        "Idempotency key has already been used "
                                + "with different refund data"
                );
            }

            return;
        }

        if (!MessageDigest.isEqual(
                storedRequestHash.getBytes(
                        StandardCharsets.UTF_8
                ),
                requestHash.getBytes(
                        StandardCharsets.UTF_8
                ))) {

            throw new IdempotencyKeyReuseException(
                    "Idempotency key has already been used "
                            + "with different refund data"
            );
        }
    }

    private String buildExistingRefundHash(
            Refund refund) {

        String canonicalRequest =
                buildCanonicalRequest(
                        refund.getPaymentId().toString(),
                        refund.getAmount(),
                        refund.getReason().name()
                );

        return sha256(canonicalRequest);
    }

    private String buildCanonicalRequest(
            String paymentId,
            BigDecimal amount,
            String reason) {

        return paymentId
                + "|"
                + amount.toPlainString()
                + "|"
                + reason;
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

            return HexFormat
                    .of()
                    .formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is not available",
                    exception
            );
        }
    }
}