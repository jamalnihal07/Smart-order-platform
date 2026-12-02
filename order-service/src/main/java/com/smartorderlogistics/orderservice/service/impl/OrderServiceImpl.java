package com.smartorderlogistics.orderservice.service.impl;

import com.smartorderlogistics.orderservice.dto.CreateOrderItemRequest;
import com.smartorderlogistics.orderservice.dto.CreateOrderRequest;
import com.smartorderlogistics.orderservice.dto.OrderItemResponse;
import com.smartorderlogistics.orderservice.dto.OrderResponse;
import com.smartorderlogistics.orderservice.dto.UpdateOrderStatusRequest;
import com.smartorderlogistics.orderservice.entity.Order;
import com.smartorderlogistics.orderservice.entity.OrderItem;
import com.smartorderlogistics.orderservice.exception.DuplicateOrderItemException;
import com.smartorderlogistics.orderservice.exception.OrderNotFoundException;
import com.smartorderlogistics.orderservice.repository.OrderRepository;
import com.smartorderlogistics.orderservice.service.OrderService;
import com.smartorderlogistics.orderservice.service.pricing.ProductPriceProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final int MONEY_SCALE = 2;

    private final OrderRepository orderRepository;

    private final ProductPriceProvider productPriceProvider;

    @Override
    @Transactional
    public OrderResponse createOrder(
            CreateOrderRequest request
    ) {

        /*
         * Validate duplicate products before contacting
         * the external/authoritative pricing provider.
         *
         * This prevents unnecessary downstream calls and
         * guarantees that duplicate items are rejected as
         * an order validation error.
         */
        Set<UUID> productIds = new HashSet<>();

        for (CreateOrderItemRequest itemRequest :
                request.getItems()) {

            UUID productId =
                    itemRequest.getProductId();

            if (!productIds.add(productId)) {
                throw new DuplicateOrderItemException(
                        productId
                );
            }
        }

        Order order =
                Order.builder()
                        .customerId(
                                request.getCustomerId()
                        )
                        .build();

        BigDecimal totalAmount =
                BigDecimal.ZERO;

        for (CreateOrderItemRequest itemRequest :
                request.getItems()) {

            UUID productId =
                    itemRequest.getProductId();

            BigDecimal unitPrice =
                    productPriceProvider.getCurrentPrice(
                            productId
                    );

            if (unitPrice == null) {
                throw new IllegalStateException(
                        "Product price provider returned a null price"
                );
            }

            unitPrice =
                    normalizeMoney(unitPrice);

            BigDecimal subtotal =
                    unitPrice
                            .multiply(
                                    BigDecimal.valueOf(
                                            itemRequest.getQuantity()
                                    )
                            )
                            .setScale(
                                    MONEY_SCALE,
                                    RoundingMode.HALF_UP
                            );

            OrderItem orderItem =
                    OrderItem.builder()
                            .productId(productId)
                            .quantity(
                                    itemRequest.getQuantity()
                            )
                            .unitPrice(unitPrice)
                            .subtotal(subtotal)
                            .build();

            order.addItem(orderItem);

            totalAmount =
                    totalAmount.add(subtotal);
        }

        order.setTotalAmount(
                totalAmount.setScale(
                        MONEY_SCALE,
                        RoundingMode.HALF_UP
                )
        );

        Order savedOrder =
                orderRepository.save(order);

        return mapToResponse(savedOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(
            UUID orderId
    ) {

        Order order =
                orderRepository.findById(orderId)
                        .orElseThrow(
                                () -> new OrderNotFoundException(
                                        orderId
                                )
                        );

        return mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<OrderResponse>
    getOrdersByCustomerId(
            UUID customerId,
            org.springframework.data.domain.Pageable pageable
    ) {

        return orderRepository
                .findByCustomerId(
                        customerId,
                        pageable
                )
                .map(this::mapToResponse);
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(
            UUID orderId,
            UpdateOrderStatusRequest request
    ) {

        Order order =
                orderRepository.findById(orderId)
                        .orElseThrow(
                                () -> new OrderNotFoundException(
                                        orderId
                                )
                        );

        /*
         * The Order aggregate owns the lifecycle rule.
         *
         * We deliberately do not set the status directly.
         */
        order.transitionTo(
                request.getStatus()
        );

        /*
         * No explicit save() is necessary.
         *
         * The entity is managed inside the current transaction,
         * so JPA dirty checking persists the status change.
         */
        return mapToResponse(order);
    }

    private OrderResponse mapToResponse(
            Order order
    ) {

        List<OrderItemResponse> itemResponses =
                order.getItems()
                        .stream()
                        .map(this::mapToItemResponse)
                        .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .customerId(order.getCustomerId())
                .status(order.getStatus())
                .totalAmount(order.getTotalAmount())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .items(itemResponses)
                .build();
    }

    private OrderItemResponse mapToItemResponse(
            OrderItem item
    ) {

        return OrderItemResponse.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subtotal(item.getSubtotal())
                .build();
    }

    private BigDecimal normalizeMoney(
            BigDecimal amount
    ) {

        if (amount.signum() < 0) {
            throw new IllegalArgumentException(
                    "Product price cannot be negative"
            );
        }

        return amount.setScale(
                MONEY_SCALE,
                RoundingMode.HALF_UP
        );
    }
}