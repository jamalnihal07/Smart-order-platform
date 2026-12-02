package com.smartorderlogistics.orderservice.service.impl;

import com.smartorderlogistics.orderservice.dto.CreateOrderItemRequest;
import com.smartorderlogistics.orderservice.dto.CreateOrderRequest;
import com.smartorderlogistics.orderservice.dto.OrderResponse;
import com.smartorderlogistics.orderservice.dto.UpdateOrderStatusRequest;
import com.smartorderlogistics.orderservice.entity.Order;
import com.smartorderlogistics.orderservice.entity.OrderStatus;
import com.smartorderlogistics.orderservice.exception.DuplicateOrderItemException;
import com.smartorderlogistics.orderservice.exception.InvalidOrderStatusTransitionException;
import com.smartorderlogistics.orderservice.exception.OrderNotFoundException;
import com.smartorderlogistics.orderservice.exception.ProductPricingUnavailableException;
import com.smartorderlogistics.orderservice.repository.OrderRepository;
import com.smartorderlogistics.orderservice.service.pricing.ProductPriceProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductPriceProvider productPriceProvider;

    @InjectMocks
    private OrderServiceImpl orderService;

    private UUID customerId;
    private UUID productId;
    private UUID secondProductId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        productId = UUID.randomUUID();
        secondProductId = UUID.randomUUID();
    }

    @Test
    void createOrder_shouldCreateOrderWithAuthoritativeProductPrice() {

        when(productPriceProvider.getCurrentPrice(productId))
                .thenReturn(new BigDecimal("100.00"));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(2)
                                .build()
                ))
                .build();

        OrderResponse response = orderService.createOrder(request);

        assertThat(response).isNotNull();
        assertThat(response.getCustomerId())
                .isEqualTo(customerId);

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.PENDING);

        assertThat(response.getTotalAmount())
                .isEqualByComparingTo("200.00");

        assertThat(response.getItems())
                .hasSize(1);

        assertThat(response.getItems().get(0).getProductId())
                .isEqualTo(productId);

        assertThat(response.getItems().get(0).getQuantity())
                .isEqualTo(2);

        assertThat(response.getItems().get(0).getUnitPrice())
                .isEqualByComparingTo("100.00");

        assertThat(response.getItems().get(0).getSubtotal())
                .isEqualByComparingTo("200.00");

        verify(productPriceProvider)
                .getCurrentPrice(productId);

        verify(orderRepository)
                .save(any(Order.class));
    }

    @Test
    void createOrder_shouldCalculateTotalForMultipleProducts() {

        when(productPriceProvider.getCurrentPrice(productId))
                .thenReturn(new BigDecimal("100.00"));

        when(productPriceProvider.getCurrentPrice(secondProductId))
                .thenReturn(new BigDecimal("25.50"));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(2)
                                .build(),
                        CreateOrderItemRequest.builder()
                                .productId(secondProductId)
                                .quantity(4)
                                .build()
                ))
                .build();

        OrderResponse response = orderService.createOrder(request);

        assertThat(response.getTotalAmount())
                .isEqualByComparingTo("302.00");

        assertThat(response.getItems())
                .hasSize(2);

        assertThat(response.getItems().get(0).getSubtotal())
                .isEqualByComparingTo("200.00");

        assertThat(response.getItems().get(1).getSubtotal())
                .isEqualByComparingTo("102.00");

        verify(productPriceProvider)
                .getCurrentPrice(productId);

        verify(productPriceProvider)
                .getCurrentPrice(secondProductId);
    }

    @Test
    void createOrder_shouldRejectDuplicateProduct() {

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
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

        assertThatThrownBy(() ->
                orderService.createOrder(request)
        )
                .isInstanceOf(DuplicateOrderItemException.class);

        verifyNoInteractions(productPriceProvider);
        verify(orderRepository, never())
                .save(any(Order.class));
    }

    @Test
    void createOrder_shouldUseAuthoritativePriceInsteadOfClientPrice() {

        when(productPriceProvider.getCurrentPrice(productId))
                .thenReturn(new BigDecimal("1499.99"));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(2)
                                .build()
                ))
                .build();

        OrderResponse response = orderService.createOrder(request);

        assertThat(response.getItems().get(0).getUnitPrice())
                .isEqualByComparingTo("1499.99");

        assertThat(response.getTotalAmount())
                .isEqualByComparingTo("2999.98");
    }

    @Test
    void createOrder_shouldNormalizePriceToTwoDecimalPlaces() {

        when(productPriceProvider.getCurrentPrice(productId))
                .thenReturn(new BigDecimal("10.999"));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(2)
                                .build()
                ))
                .build();

        OrderResponse response = orderService.createOrder(request);

        assertThat(response.getItems().get(0).getUnitPrice())
                .isEqualByComparingTo("11.00");

        assertThat(response.getItems().get(0).getSubtotal())
                .isEqualByComparingTo("22.00");

        assertThat(response.getTotalAmount())
                .isEqualByComparingTo("22.00");
    }

    @Test
    void createOrder_shouldRejectNegativeAuthoritativePrice() {

        when(productPriceProvider.getCurrentPrice(productId))
                .thenReturn(new BigDecimal("-10.00"));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(1)
                                .build()
                ))
                .build();

        assertThatThrownBy(() ->
                orderService.createOrder(request)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product price cannot be negative");

        verify(orderRepository, never())
                .save(any(Order.class));
    }

    @Test
    void createOrder_shouldRejectUnavailablePricing() {

        when(productPriceProvider.getCurrentPrice(productId))
                .thenThrow(new ProductPricingUnavailableException(productId));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(1)
                                .build()
                ))
                .build();

        assertThatThrownBy(() ->
                orderService.createOrder(request)
        )
                .isInstanceOf(ProductPricingUnavailableException.class);

        verify(orderRepository, never())
                .save(any(Order.class));
    }

    @Test
    void createOrder_shouldPersistCorrectAggregate() {

        when(productPriceProvider.getCurrentPrice(productId))
                .thenReturn(new BigDecimal("250.00"));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CreateOrderRequest request = CreateOrderRequest.builder()
                .customerId(customerId)
                .items(List.of(
                        CreateOrderItemRequest.builder()
                                .productId(productId)
                                .quantity(3)
                                .build()
                ))
                .build();

        orderService.createOrder(request);

        ArgumentCaptor<Order> orderCaptor =
                ArgumentCaptor.forClass(Order.class);

        verify(orderRepository)
                .save(orderCaptor.capture());

        Order persistedOrder = orderCaptor.getValue();

        assertThat(persistedOrder.getCustomerId())
                .isEqualTo(customerId);

        assertThat(persistedOrder.getStatus())
                .isEqualTo(OrderStatus.PENDING);

        assertThat(persistedOrder.getTotalAmount())
                .isEqualByComparingTo("750.00");

        assertThat(persistedOrder.getItems())
                .hasSize(1);

        assertThat(persistedOrder.getItems().get(0).getOrder())
                .isSameAs(persistedOrder);

        assertThat(persistedOrder.getItems().get(0).getProductId())
                .isEqualTo(productId);

        assertThat(persistedOrder.getItems().get(0).getQuantity())
                .isEqualTo(3);

        assertThat(persistedOrder.getItems().get(0).getUnitPrice())
                .isEqualByComparingTo("250.00");

        assertThat(persistedOrder.getItems().get(0).getSubtotal())
                .isEqualByComparingTo("750.00");
    }

    @Test
    void getOrderById_shouldReturnOrder() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.PENDING
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        OrderResponse response =
                orderService.getOrderById(orderId);

        assertThat(response).isNotNull();
        assertThat(response.getId())
                .isEqualTo(orderId);

        assertThat(response.getCustomerId())
                .isEqualTo(customerId);

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.PENDING);

        verify(orderRepository)
                .findById(orderId);
    }

    @Test
    void getOrderById_shouldThrowWhenOrderDoesNotExist() {

        UUID orderId = UUID.randomUUID();

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                orderService.getOrderById(orderId)
        )
                .isInstanceOf(OrderNotFoundException.class);

        verify(orderRepository)
                .findById(orderId);
    }

    @Test
    void getOrdersByCustomerId_shouldReturnPage() {

        Order firstOrder = createOrder(
                UUID.randomUUID(),
                customerId,
                OrderStatus.PENDING
        );

        Order secondOrder = createOrder(
                UUID.randomUUID(),
                customerId,
                OrderStatus.CONFIRMED
        );

        Pageable pageable = PageRequest.of(0, 20);

        Page<Order> orderPage =
                new PageImpl<>(
                        List.of(firstOrder, secondOrder),
                        pageable,
                        2
                );

        when(orderRepository.findByCustomerId(
                customerId,
                pageable
        )).thenReturn(orderPage);

        Page<OrderResponse> result =
                orderService.getOrdersByCustomerId(
                        customerId,
                        pageable
                );

        assertThat(result.getContent())
                .hasSize(2);

        assertThat(result.getTotalElements())
                .isEqualTo(2);

        assertThat(result.getContent().get(0).getCustomerId())
                .isEqualTo(customerId);

        assertThat(result.getContent().get(1).getCustomerId())
                .isEqualTo(customerId);

        verify(orderRepository)
                .findByCustomerId(customerId, pageable);
    }

    @Test
    void updateOrderStatus_shouldConfirmPendingOrder() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.PENDING
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CONFIRMED)
                        .build();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId,
                        request
                );

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.CONFIRMED);

        verify(orderRepository)
                .findById(orderId);
    }

    @Test
    void updateOrderStatus_shouldCancelPendingOrder() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.PENDING
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CANCELLED)
                        .build();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId,
                        request
                );

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void updateOrderStatus_shouldAllowConfirmedToProcessing() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.CONFIRMED
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.PROCESSING)
                        .build();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId,
                        request
                );

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.PROCESSING);
    }

    @Test
    void updateOrderStatus_shouldAllowProcessingToShipped() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.PROCESSING
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.SHIPPED)
                        .build();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId,
                        request
                );

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void updateOrderStatus_shouldAllowShippedToDelivered() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.SHIPPED
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.DELIVERED)
                        .build();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId,
                        request
                );

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void updateOrderStatus_shouldRejectInvalidTransition() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.SHIPPED
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CANCELLED)
                        .build();

        assertThatThrownBy(() ->
                orderService.updateOrderStatus(
                        orderId,
                        request
                )
        )
                .isInstanceOf(
                        InvalidOrderStatusTransitionException.class
                );

        assertThat(order.getStatus())
                .isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void updateOrderStatus_shouldRejectDeliveredToCancelled() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.DELIVERED
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CANCELLED)
                        .build();

        assertThatThrownBy(() ->
                orderService.updateOrderStatus(
                        orderId,
                        request
                )
        )
                .isInstanceOf(
                        InvalidOrderStatusTransitionException.class
                );

        assertThat(order.getStatus())
                .isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void updateOrderStatus_shouldRejectCancelledToConfirmed() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.CANCELLED
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CONFIRMED)
                        .build();

        assertThatThrownBy(() ->
                orderService.updateOrderStatus(
                        orderId,
                        request
                )
        )
                .isInstanceOf(
                        InvalidOrderStatusTransitionException.class
                );

        assertThat(order.getStatus())
                .isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void updateOrderStatus_shouldTreatSameStatusAsIdempotent() {

        UUID orderId = UUID.randomUUID();

        Order order = createOrder(
                orderId,
                customerId,
                OrderStatus.CONFIRMED
        );

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CONFIRMED)
                        .build();

        OrderResponse response =
                orderService.updateOrderStatus(
                        orderId,
                        request
                );

        assertThat(response.getStatus())
                .isEqualTo(OrderStatus.CONFIRMED);

        verify(orderRepository)
                .findById(orderId);
    }

    @Test
    void updateOrderStatus_shouldThrowWhenOrderDoesNotExist() {

        UUID orderId = UUID.randomUUID();

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.empty());

        UpdateOrderStatusRequest request =
                UpdateOrderStatusRequest.builder()
                        .status(OrderStatus.CONFIRMED)
                        .build();

        assertThatThrownBy(() ->
                orderService.updateOrderStatus(
                        orderId,
                        request
                )
        )
                .isInstanceOf(OrderNotFoundException.class);

        verify(orderRepository)
                .findById(orderId);
    }

    private Order createOrder(
            UUID orderId,
            UUID customerId,
            OrderStatus status
    ) {

        return Order.builder()
                .id(orderId)
                .customerId(customerId)
                .status(status)
                .totalAmount(BigDecimal.ZERO)
                .build();
    }
}