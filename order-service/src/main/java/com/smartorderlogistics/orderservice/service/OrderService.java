package com.smartorderlogistics.orderservice.service;

import com.smartorderlogistics.orderservice.dto.CreateOrderRequest;
import com.smartorderlogistics.orderservice.dto.OrderResponse;
import com.smartorderlogistics.orderservice.dto.UpdateOrderStatusRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface OrderService {

    OrderResponse createOrder(CreateOrderRequest request);

    OrderResponse getOrderById(UUID orderId);

    Page<OrderResponse> getOrdersByCustomerId(
            UUID customerId,
            Pageable pageable
    );

    OrderResponse updateOrderStatus(
            UUID orderId,
            UpdateOrderStatusRequest request
    );
}