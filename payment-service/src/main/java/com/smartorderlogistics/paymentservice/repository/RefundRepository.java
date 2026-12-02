package com.smartorderlogistics.paymentservice.repository;

import com.smartorderlogistics.paymentservice.entity.Refund;
import com.smartorderlogistics.paymentservice.entity.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface RefundRepository
        extends JpaRepository<Refund, UUID> {

    Optional<Refund> findByIdempotencyKey(
            String idempotencyKey
    );

    Page<Refund> findByPaymentId(
            UUID paymentId,
            Pageable pageable
    );

    Page<Refund> findByPaymentIdAndStatus(
            UUID paymentId,
            RefundStatus status,
            Pageable pageable
    );

    Optional<Refund> findByProviderRefundId(
            String providerRefundId
    );

    boolean existsByIdempotencyKey(
            String idempotencyKey
    );

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0)
            FROM Refund r
            WHERE r.paymentId = :paymentId
              AND r.status = :status
            """)
    BigDecimal sumAmountByPaymentIdAndStatus(
            @Param("paymentId") UUID paymentId,
            @Param("status") RefundStatus status
    );
}