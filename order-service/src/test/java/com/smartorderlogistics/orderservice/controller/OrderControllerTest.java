package com.smartorderlogistics.orderservice.controller;

import com.smartorderlogistics.orderservice.dto.CreateOrderItemRequest;
import com.smartorderlogistics.orderservice.dto.CreateOrderRequest;
import com.smartorderlogistics.orderservice.dto.OrderItemResponse;
import com.smartorderlogistics.orderservice.dto.OrderResponse;
import com.smartorderlogistics.orderservice.dto.UpdateOrderStatusRequest;
import com.smartorderlogistics.orderservice.entity.OrderStatus;
import com.smartorderlogistics.orderservice.exception.DuplicateOrderItemException;
import com.smartorderlogistics.orderservice.exception.InvalidOrderStatusTransitionException;
import com.smartorderlogistics.orderservice.exception.OrderNotFoundException;
import com.smartorderlogistics.orderservice.exception.ProductPricingUnavailableException;
import com.smartorderlogistics.orderservice.service.OrderService;

import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderService orderService;

    @Test
    void createOrder_shouldReturnCreatedResponse() throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(2)
                                .build()
                ))
                .build();

        OrderResponse response = createOrderResponse(
                orderId,
                customerId,
                OrderStatus.PENDING,
                new BigDecimal("200.00"),
                List.of(
                        OrderItemResponse.builder()
                                .id(UUID.randomUUID())
                                .productId(productId)
                                .quantity(2)
                                .unitPrice(new BigDecimal("100.00"))
                                .subtotal(new BigDecimal("200.00"))
                                .build()
                )
        );

        when(orderService.createOrder(any(CreateOrderRequest.class)))
                .thenReturn(response);

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(orderId.toString()))
                .andExpect(jsonPath("$.customerId")
                        .value(customerId.toString()))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.totalAmount")
                        .value(200.00))
                .andExpect(jsonPath("$.items.length()")
                        .value(1))
                .andExpect(jsonPath("$.items[0].productId")
                        .value(productId.toString()))
                .andExpect(jsonPath("$.items[0].quantity")
                        .value(2));

        verify(orderService)
                .createOrder(any(CreateOrderRequest.class));
    }

    @Test
    void createOrder_shouldRejectMissingCustomerId() throws Exception {

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(null)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(UUID.randomUUID())
                                .quantity(1)
                                .build()
                ))
                .build();

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .createOrder(any(CreateOrderRequest.class));
    }

    @Test
    void createOrder_shouldRejectEmptyItems() throws Exception {

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(UUID.randomUUID())
                .items(List.of())
                .build();

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .createOrder(any(CreateOrderRequest.class));
    }

    @Test
    void createOrder_shouldRejectInvalidQuantity() throws Exception {

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(UUID.randomUUID())
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(UUID.randomUUID())
                                .quantity(0)
                                .build()
                ))
                .build();

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .createOrder(any(CreateOrderRequest.class));
    }

    @Test
    void createOrder_shouldRejectMissingProductId() throws Exception {

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(UUID.randomUUID())
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(null)
                                .quantity(1)
                                .build()
                ))
                .build();

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .createOrder(any(CreateOrderRequest.class));
    }

    @Test
    void createOrder_shouldReturnNotFoundWhenOrderCreationDependencyFails()
            throws Exception {

        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(1)
                                .build()
                ))
                .build();

        when(orderService.createOrder(any(CreateOrderRequest.class)))
                .thenThrow(new OrderNotFoundException(UUID.randomUUID()));

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isNotFound());

        verify(orderService)
                .createOrder(any(CreateOrderRequest.class));
    }

    @Test
    void createOrder_shouldReturnBadRequestForDuplicateProduct()
            throws Exception {

        UUID productId = UUID.randomUUID();

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(UUID.randomUUID())
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(1)
                                .build(),
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(2)
                                .build()
                ))
                .build();

        when(orderService.createOrder(any(CreateOrderRequest.class)))
                .thenThrow(new DuplicateOrderItemException(productId));

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        verify(orderService)
                .createOrder(any(CreateOrderRequest.class));
    }

    @Test
    void createOrder_shouldReturnServiceUnavailableWhenPricingUnavailable()
            throws Exception {

        UUID productId = UUID.randomUUID();

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(UUID.randomUUID())
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(1)
                                .build()
                ))
                .build();

        when(orderService.createOrder(any(CreateOrderRequest.class)))
                .thenThrow(
                        new ProductPricingUnavailableException(productId)
                );

        mockMvc.perform(
                        post("/api/v1/orders")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isServiceUnavailable());

        verify(orderService)
                .createOrder(any(CreateOrderRequest.class));
    }

    @Test
    void getOrderById_shouldReturnOrder() throws Exception {

        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        OrderResponse response = createOrderResponse(
                orderId,
                customerId,
                OrderStatus.PENDING,
                new BigDecimal("150.00"),
                List.of()
        );

        when(orderService.getOrderById(orderId))
                .thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/orders/{orderId}", orderId)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(orderId.toString()))
                .andExpect(jsonPath("$.customerId")
                        .value(customerId.toString()))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.totalAmount")
                        .value(150.00));

        verify(orderService)
                .getOrderById(orderId);
    }

    @Test
    void getOrderById_shouldReturnNotFound() throws Exception {

        UUID orderId = UUID.randomUUID();

        when(orderService.getOrderById(orderId))
                .thenThrow(new OrderNotFoundException(orderId));

        mockMvc.perform(
                        get("/api/v1/orders/{orderId}", orderId)
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isNotFound());

        verify(orderService)
                .getOrderById(orderId);
    }

    @Test
    void getOrderById_shouldRejectMalformedUuid() throws Exception {

        mockMvc.perform(
                        get("/api/v1/orders/not-a-valid-uuid")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .getOrderById(any());
    }

    @Test
    void updateOrderStatus_shouldReturnUpdatedOrder() throws Exception {

        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CONFIRMED)
                        .build();

        OrderResponse response = createOrderResponse(
                orderId,
                customerId,
                OrderStatus.CONFIRMED,
                new BigDecimal("200.00"),
                List.of()
        );

        when(orderService.updateOrderStatus(
                eq(orderId),
                any(UpdateOrderStatusRequest.class)
        )).thenReturn(response);

        mockMvc.perform(
                        patch("/api/v1/orders/{orderId}/status", orderId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(orderId.toString()))
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMED"));

        verify(orderService)
                .updateOrderStatus(
                        eq(orderId),
                        any(UpdateOrderStatusRequest.class)
                );
    }

    @Test
    void updateOrderStatus_shouldRejectMissingStatus() throws Exception {

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(null)
                        .build();

        UUID orderId = UUID.randomUUID();

        mockMvc.perform(
                        patch("/api/v1/orders/{orderId}/status", orderId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .updateOrderStatus(
                        any(UUID.class),
                        any(UpdateOrderStatusRequest.class)
                );
    }

    @Test
    void updateOrderStatus_shouldRejectInvalidTransition()
            throws Exception {

        UUID orderId = UUID.randomUUID();

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CANCELLED)
                        .build();

        when(orderService.updateOrderStatus(
                eq(orderId),
                any(UpdateOrderStatusRequest.class)
        )).thenThrow(
                new InvalidOrderStatusTransitionException(
                        OrderStatus.SHIPPED,
                        OrderStatus.CANCELLED
                )
        );

        mockMvc.perform(
                        patch("/api/v1/orders/{orderId}/status", orderId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isConflict());

        verify(orderService)
                .updateOrderStatus(
                        eq(orderId),
                        any(UpdateOrderStatusRequest.class)
                );
    }

    @Test
    void updateOrderStatus_shouldReturnNotFound() throws Exception {

        UUID orderId = UUID.randomUUID();

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CONFIRMED)
                        .build();

        when(orderService.updateOrderStatus(
                eq(orderId),
                any(UpdateOrderStatusRequest.class)
        )).thenThrow(
                new OrderNotFoundException(orderId)
        );

        mockMvc.perform(
                        patch("/api/v1/orders/{orderId}/status", orderId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isNotFound());

        verify(orderService)
                .updateOrderStatus(
                        eq(orderId),
                        any(UpdateOrderStatusRequest.class)
                );
    }

    @Test
    void updateOrderStatus_shouldRejectMalformedUuid()
            throws Exception {

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CONFIRMED)
                        .build();

        mockMvc.perform(
                        patch("/api/v1/orders/not-a-valid-uuid/status")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .updateOrderStatus(
                        any(UUID.class),
                        any(UpdateOrderStatusRequest.class)
                );
    }

    @Test
    void updateOrderStatus_shouldRejectMissingRequestBody()
            throws Exception {

        UUID orderId = UUID.randomUUID();

        mockMvc.perform(
                        patch("/api/v1/orders/{orderId}/status", orderId)
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .updateOrderStatus(
                        any(UUID.class),
                        any(UpdateOrderStatusRequest.class)
                );
    }

    @Test
    void getOrdersByCustomerId_shouldReturnPagedResponse()
            throws Exception {

        UUID customerId = UUID.randomUUID();

        OrderResponse firstOrder = createOrderResponse(
                UUID.randomUUID(),
                customerId,
                OrderStatus.PENDING,
                new BigDecimal("100.00"),
                List.of()
        );

        OrderResponse secondOrder = createOrderResponse(
                UUID.randomUUID(),
                customerId,
                OrderStatus.CONFIRMED,
                new BigDecimal("200.00"),
                List.of()
        );

        Page<OrderResponse> response =
                new PageImpl<>(
                        List.of(firstOrder, secondOrder),
                        PageRequest.of(0, 20),
                        2
                );

        when(orderService.getOrdersByCustomerId(
                eq(customerId),
                any(Pageable.class)
        )).thenReturn(response);

        mockMvc.perform(
                        get(
                                "/api/v1/orders/customer/{customerId}",
                                customerId
                        )
                                .param("page", "0")
                                .param("size", "20")
                                .param("sortBy", "createdAt")
                                .param("direction", "desc")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()")
                        .value(2))
                .andExpect(jsonPath("$.totalElements")
                        .value(2))
                .andExpect(jsonPath("$.content[0].status")
                        .value("PENDING"))
                .andExpect(jsonPath("$.content[1].status")
                        .value("CONFIRMED"));

        verify(orderService)
                .getOrdersByCustomerId(
                        eq(customerId),
                        any(Pageable.class)
                );
    }

    @Test
    void getOrdersByCustomerId_shouldRejectMalformedCustomerId()
            throws Exception {

        mockMvc.perform(
                        get("/api/v1/orders/customer/not-a-valid-uuid")
                                .accept(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .getOrdersByCustomerId(
                        any(UUID.class),
                        any(Pageable.class)
                );
    }

    @Test
    void getOrdersByCustomerId_shouldRejectNegativePage()
            throws Exception {

        UUID customerId = UUID.randomUUID();

        mockMvc.perform(
                        get(
                                "/api/v1/orders/customer/{customerId}",
                                customerId
                        )
                                .param("page", "-1")
                                .param("size", "20")
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .getOrdersByCustomerId(
                        any(UUID.class),
                        any(Pageable.class)
                );
    }

    @Test
    void getOrdersByCustomerId_shouldRejectZeroPageSize()
            throws Exception {

        UUID customerId = UUID.randomUUID();

        mockMvc.perform(
                        get(
                                "/api/v1/orders/customer/{customerId}",
                                customerId
                        )
                                .param("page", "0")
                                .param("size", "0")
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .getOrdersByCustomerId(
                        any(UUID.class),
                        any(Pageable.class)
                );
    }

    @Test
    void getOrdersByCustomerId_shouldRejectPageSizeAboveMaximum()
            throws Exception {

        UUID customerId = UUID.randomUUID();

        mockMvc.perform(
                        get(
                                "/api/v1/orders/customer/{customerId}",
                                customerId
                        )
                                .param("page", "0")
                                .param("size", "101")
                )
                .andExpect(status().isBadRequest());

        verify(orderService, never())
                .getOrdersByCustomerId(
                        any(UUID.class),
                        any(Pageable.class)
                );
    }

    private OrderResponse createOrderResponse(
            UUID orderId,
            UUID customerId,
            OrderStatus status,
            BigDecimal totalAmount,
            List<OrderItemResponse> items
    ) {

        Instant now = Instant.now();

        return OrderResponse.builder()
                .id(orderId)
                .customerId(customerId)
                .status(status)
                .totalAmount(totalAmount)
                .createdAt(now)
                .updatedAt(now)
                .items(items)
                .build();
    }
}