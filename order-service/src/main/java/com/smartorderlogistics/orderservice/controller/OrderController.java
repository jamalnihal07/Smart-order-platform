package com.smartorderlogistics.orderservice.controller;

import com.smartorderlogistics.orderservice.config.ApiConstants;
import com.smartorderlogistics.orderservice.config.OrderSortField;
import com.smartorderlogistics.orderservice.dto.CreateOrderRequest;
import com.smartorderlogistics.orderservice.dto.OrderResponse;
import com.smartorderlogistics.orderservice.dto.UpdateOrderStatusRequest;
import com.smartorderlogistics.orderservice.exception.InvalidRequestParameterException;
import com.smartorderlogistics.orderservice.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request
    ) {
        OrderResponse response = orderService.createOrder(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderById(
            @PathVariable
            @NotNull(message = "Order ID is required")
            UUID orderId
    ) {
        return ResponseEntity.ok(
                orderService.getOrderById(orderId)
        );
    }

    @PatchMapping("/{orderId}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable
            @NotNull(message = "Order ID is required")
            UUID orderId,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        return ResponseEntity.ok(
                orderService.updateOrderStatus(
                        orderId,
                        request
                )
        );
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<Page<OrderResponse>> getOrdersByCustomerId(
            @PathVariable
            @NotNull(message = "Customer ID is required")
            UUID customerId,

            @RequestParam(
                    defaultValue = "0"
            )
            int page,

            @RequestParam(
                    defaultValue = "20"
            )
            int size,

            @RequestParam(
                    defaultValue = "createdAt"
            )
            String sortBy,

            @RequestParam(
                    defaultValue = "desc"
            )
            String direction
    ) {
        Pageable pageable = buildPageable(
                page,
                size,
                sortBy,
                direction
        );

        return ResponseEntity.ok(
                orderService.getOrdersByCustomerId(
                        customerId,
                        pageable
                )
        );
    }

    private Pageable buildPageable(
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        validatePage(page);
        validatePageSize(size);

        String normalizedSortBy = normalizeSortBy(sortBy);
        Sort.Direction sortDirection = parseDirection(direction);

        return PageRequest.of(
                page,
                size,
                Sort.by(
                        sortDirection,
                        normalizedSortBy
                )
        );
    }

    private void validatePage(int page) {
        if (page < 0) {
            throw new InvalidRequestParameterException(
                    "Page number cannot be negative"
            );
        }
    }

    private void validatePageSize(int size) {
        if (size < 1 || size > ApiConstants.MAX_PAGE_SIZE) {
            throw new InvalidRequestParameterException(
                    "Page size must be between 1 and "
                            + ApiConstants.MAX_PAGE_SIZE
            );
        }
    }

    private String normalizeSortBy(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return ApiConstants.DEFAULT_SORT_BY;
        }

        String normalizedSortBy = sortBy.trim();

        if (!OrderSortField.isSupported(normalizedSortBy)) {
            throw new InvalidRequestParameterException(
                    "Unsupported sort field: "
                            + normalizedSortBy
                            + ". Supported fields: "
                            + getSupportedSortFields()
            );
        }

        return normalizedSortBy;
    }

    private Sort.Direction parseDirection(String direction) {
        if (direction == null || direction.isBlank()) {
            return Sort.Direction.DESC;
        }

        try {
            return Sort.Direction.fromString(
                    direction.trim()
            );
        } catch (IllegalArgumentException exception) {
            throw new InvalidRequestParameterException(
                    "Invalid sort direction: "
                            + direction
                            + ". Supported values: asc, desc"
            );
        }
    }

    private String getSupportedSortFields() {
        return "createdAt, updatedAt, totalAmount, status";
    }
}