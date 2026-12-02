package com.smartorderlogistics.orderservice.dto;

import com.smartorderlogistics.orderservice.entity.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {

    private UUID id;

    private UUID customerId;

    private OrderStatus status;

    private BigDecimal totalAmount;

    private Instant createdAt;

    private Instant updatedAt;

    private List<OrderItemResponse> items;
}