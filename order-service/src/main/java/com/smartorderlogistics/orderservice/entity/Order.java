package com.smartorderlogistics.orderservice.entity;

import com.smartorderlogistics.orderservice.exception.InvalidOrderStatusTransitionException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 30
    )
    @Builder.Default
    private OrderStatus status =
            OrderStatus.PENDING;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "payment_workflow_status",
            nullable = false,
            length = 20
    )
    @Builder.Default
    private PaymentWorkflowStatus paymentWorkflowStatus =
            PaymentWorkflowStatus.PENDING;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(
            name = "inventory_reservation_status",
            nullable = false,
            length = 20
    )
    @Builder.Default
    private InventoryReservationStatus
            inventoryReservationStatus =
            InventoryReservationStatus.PENDING;

    @NotNull
    @PositiveOrZero
    @Column(
            name = "total_amount",
            nullable = false,
            precision = 19,
            scale = 2
    )
    @Builder.Default
    private BigDecimal totalAmount =
            BigDecimal.ZERO;

    @Version
    @Column(
            name = "version",
            nullable = false
    )
    private Long version;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private Instant updatedAt;

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<OrderItem> items =
            new ArrayList<>();

    @PrePersist
    protected void onCreate() {

        Instant now =
                Instant.now();

        this.createdAt = now;
        this.updatedAt = now;

        if (this.status == null) {
            this.status =
                    OrderStatus.PENDING;
        }

        if (this.paymentWorkflowStatus == null) {
            this.paymentWorkflowStatus =
                    PaymentWorkflowStatus.PENDING;
        }

        if (this.inventoryReservationStatus == null) {
            this.inventoryReservationStatus =
                    InventoryReservationStatus.PENDING;
        }

        if (this.totalAmount == null) {
            this.totalAmount =
                    BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt =
                Instant.now();
    }

    public void addItem(
            OrderItem item
    ) {

        if (item == null) {
            throw new IllegalArgumentException(
                    "Order item cannot be null"
            );
        }

        if (item.getSubtotal() == null) {
            throw new IllegalArgumentException(
                    "Order item subtotal cannot be null"
            );
        }

        items.add(item);

        item.setOrder(this);

        BigDecimal currentTotal =
                totalAmount == null
                        ? BigDecimal.ZERO
                        : totalAmount;

        totalAmount =
                currentTotal.add(
                        item.getSubtotal()
                );
    }

    public void removeItem(
            OrderItem item
    ) {

        if (item == null) {
            return;
        }

        if (items.remove(item)) {

            if (item.getSubtotal() != null) {

                BigDecimal currentTotal =
                        totalAmount == null
                                ? BigDecimal.ZERO
                                : totalAmount;

                totalAmount =
                        currentTotal.subtract(
                                item.getSubtotal()
                        );
            }

            item.setOrder(null);
        }
    }

    public void transitionTo(
            OrderStatus newStatus
    ) {

        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "Order status cannot be null"
            );
        }

        if (this.status == newStatus) {
            return;
        }

        if (!isValidTransition(
                this.status,
                newStatus
        )) {

            throw new InvalidOrderStatusTransitionException(
                    this.status,
                    newStatus
            );
        }

        this.status =
                newStatus;
    }

    /**
     * Attempts to confirm the order after all required
     * distributed workflow dependencies have completed.
     *
     * The order can only become CONFIRMED when:
     *
     * 1. Payment has completed successfully.
     * 2. Inventory has been reserved successfully.
     *
     * Payment and Inventory events can arrive in either order.
     */
    public boolean tryConfirmAfterDependencies() {

        if (this.status == OrderStatus.CANCELLED
                || this.status == OrderStatus.DELIVERED) {

            return false;
        }

        boolean paymentCompleted =
                this.paymentWorkflowStatus
                        == PaymentWorkflowStatus.COMPLETED;

        boolean inventoryReserved =
                this.inventoryReservationStatus
                        == InventoryReservationStatus.RESERVED;

        if (!paymentCompleted
                || !inventoryReserved) {

            return false;
        }

        if (this.status == OrderStatus.PENDING) {

            transitionTo(
                    OrderStatus.CONFIRMED
            );

            return true;
        }

        return this.status ==
                OrderStatus.CONFIRMED;
    }

    private boolean isValidTransition(
            OrderStatus currentStatus,
            OrderStatus newStatus
    ) {

        return switch (currentStatus) {

            case PENDING ->
                    newStatus == OrderStatus.CONFIRMED
                            || newStatus == OrderStatus.CANCELLED;

            case CONFIRMED ->
                    newStatus == OrderStatus.PROCESSING
                            || newStatus == OrderStatus.CANCELLED;

            case PROCESSING ->
                    newStatus == OrderStatus.SHIPPED;

            case SHIPPED ->
                    newStatus == OrderStatus.DELIVERED;

            case DELIVERED,
                 CANCELLED ->
                    false;
        };
    }
}