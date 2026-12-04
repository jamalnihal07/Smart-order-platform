package com.smartorderlogistics.orderservice.repository;

import com.smartorderlogistics.orderservice.entity.Order;
import com.smartorderlogistics.orderservice.entity.OrderItem;
import com.smartorderlogistics.orderservice.entity.OrderStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;

import org.springframework.dao.OptimisticLockingFailureException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@Testcontainers
class OrderRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private UUID customerId;

    private UUID secondCustomerId;

    @BeforeEach
    void setUp() {

        // The container is shared across methods; clear child rows first.
        orderItemRepository.deleteAll();

        orderRepository.deleteAll();

        orderItemRepository.flush();
        orderRepository.flush();

        entityManager.clear();

        customerId = UUID.randomUUID();
        secondCustomerId = UUID.randomUUID();
    }

    @Test
    void shouldSaveOrderWithItems() {

        Order order = createOrder(customerId);

        OrderItem item = createOrderItem(
                order,
                UUID.randomUUID(),
                2,
                new BigDecimal("150.00")
        );

        order.addItem(item);

        Order savedOrder = orderRepository.saveAndFlush(order);

        assertThat(savedOrder.getId())
                .isNotNull();

        assertThat(savedOrder.getCustomerId())
                .isEqualTo(customerId);

        assertThat(savedOrder.getStatus())
                .isEqualTo(OrderStatus.PENDING);

        assertThat(savedOrder.getTotalAmount())
                .isEqualByComparingTo("300.00");

        assertThat(savedOrder.getCreatedAt())
                .isNotNull();

        assertThat(savedOrder.getUpdatedAt())
                .isNotNull();

        assertThat(savedOrder.getItems())
                .hasSize(1);

        assertThat(
                savedOrder.getItems()
                        .get(0)
                        .getProductId()
        )
                .isEqualTo(item.getProductId());

        assertThat(
                savedOrder.getItems()
                        .get(0)
                        .getQuantity()
        )
                .isEqualTo(2);

        assertThat(
                savedOrder.getItems()
                        .get(0)
                        .getUnitPrice()
        )
                .isEqualByComparingTo("150.00");

        assertThat(
                savedOrder.getItems()
                        .get(0)
                        .getSubtotal()
        )
                .isEqualByComparingTo("300.00");
    }

    @Test
    void shouldFindOrdersByCustomerId() {

        Order firstOrder = createOrder(customerId);

        firstOrder.setTotalAmount(
                new BigDecimal("100.00")
        );

        Order secondOrder = createOrder(customerId);

        secondOrder.setTotalAmount(
                new BigDecimal("200.00")
        );

        orderRepository.save(firstOrder);
        orderRepository.save(secondOrder);

        orderRepository.flush();

        entityManager.clear();

        Page<Order> result =
                orderRepository.findByCustomerId(
                        customerId,
                        PageRequest.of(0, 10)
                );

        assertThat(result.getContent())
                .hasSize(2);

        assertThat(result.getContent())
                .allMatch(order ->
                        order.getCustomerId()
                                .equals(customerId)
                );
    }

    @Test
    void shouldNotReturnOrdersBelongingToAnotherCustomer() {

        Order firstCustomerOrder =
                createOrder(customerId);

        Order secondCustomerOrder =
                createOrder(secondCustomerId);

        orderRepository.save(firstCustomerOrder);
        orderRepository.save(secondCustomerOrder);

        orderRepository.flush();

        entityManager.clear();

        Page<Order> result =
                orderRepository.findByCustomerId(
                        customerId,
                        PageRequest.of(0, 10)
                );

        assertThat(result.getContent())
                .hasSize(1);

        assertThat(
                result.getContent()
                        .get(0)
                        .getCustomerId()
        )
                .isEqualTo(customerId);
    }

    @Test
    void shouldFindOrdersByStatus() {

        Order pendingOrder =
                createOrder(customerId);

        Order confirmedOrder =
                createOrder(customerId);

        confirmedOrder.transitionTo(
                OrderStatus.CONFIRMED
        );

        orderRepository.save(pendingOrder);
        orderRepository.save(confirmedOrder);

        orderRepository.flush();

        entityManager.clear();

        Page<Order> result =
                orderRepository.findByStatus(
                        OrderStatus.CONFIRMED,
                        PageRequest.of(0, 10)
                );

        assertThat(result.getContent())
                .hasSize(1);

        assertThat(
                result.getContent()
                        .get(0)
                        .getStatus()
        )
                .isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void shouldInitializeVersionToZeroWhenOrderIsCreated() {

        Order order = createOrder(customerId);

        Order savedOrder =
                orderRepository.saveAndFlush(order);

        assertThat(savedOrder.getVersion())
                .isZero();
    }

    @Test
    void shouldIncrementVersionWhenOrderIsUpdated() {

        Order order = createOrder(customerId);

        Order savedOrder =
                orderRepository.saveAndFlush(order);

        assertThat(savedOrder.getVersion())
                .isZero();

        savedOrder.transitionTo(
                OrderStatus.CONFIRMED
        );

        orderRepository.saveAndFlush(savedOrder);

        assertThat(savedOrder.getVersion())
                .isEqualTo(1L);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldRejectStaleUpdateUsingOptimisticLocking() {

        Order order = createOrder(customerId);

        Order savedOrder =
                orderRepository.saveAndFlush(order);

        UUID orderId = savedOrder.getId();

        assertThat(savedOrder.getVersion())
                .isZero();

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        /*
         * Transaction 1:
         *
         * Load the order and return it.
         *
         * After this transaction finishes,
         * the entity becomes detached.
         */
        Order staleOrder =
                transactionTemplate.execute(
                        status ->
                                orderRepository
                                        .findById(orderId)
                                        .orElseThrow()
                );

        assertThat(staleOrder)
                .isNotNull();

        assertThat(staleOrder.getVersion())
                .isZero();

        /*
         * Transaction 2:
         *
         * Another transaction updates the same order.
         *
         * Version changes:
         *
         * 0 -> 1
         */
        transactionTemplate.executeWithoutResult(
                status -> {

                    Order currentOrder =
                            orderRepository
                                    .findById(orderId)
                                    .orElseThrow();

                    currentOrder.transitionTo(
                            OrderStatus.CONFIRMED
                    );

                    orderRepository.saveAndFlush(
                            currentOrder
                    );
                }
        );

        /*
         * The stale entity still contains:
         *
         * version = 0
         *
         * But the database now contains:
         *
         * version = 1
         */
        assertThat(staleOrder.getVersion())
                .isZero();

        staleOrder.transitionTo(
                OrderStatus.CANCELLED
        );

        /*
         * Transaction 3:
         *
         * Attempt to update using the stale version.
         *
         * Hibernate will detect that the database
         * version no longer matches the entity version.
         */
        assertThatThrownBy(
                () ->
                        transactionTemplate
                                .executeWithoutResult(
                                        status -> {

                                            orderRepository
                                                    .saveAndFlush(
                                                            staleOrder
                                                    );
                                        }
                                )
        )
                .isInstanceOf(
                        OptimisticLockingFailureException.class
                );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void shouldPreserveLatestStateAfterStaleUpdateFails() {

        Order order = createOrder(customerId);

        Order savedOrder =
                orderRepository.saveAndFlush(order);

        UUID orderId = savedOrder.getId();

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        /*
         * First transaction loads version 0.
         */
        Order staleOrder =
                transactionTemplate.execute(
                        status ->
                                orderRepository
                                        .findById(orderId)
                                        .orElseThrow()
                );

        /*
         * Second transaction changes:
         *
         * PENDING -> CONFIRMED
         *
         * Version:
         *
         * 0 -> 1
         */
        transactionTemplate.executeWithoutResult(
                status -> {

                    Order currentOrder =
                            orderRepository
                                    .findById(orderId)
                                    .orElseThrow();

                    currentOrder.transitionTo(
                            OrderStatus.CONFIRMED
                    );

                    orderRepository.saveAndFlush(
                            currentOrder
                    );
                }
        );

        /*
         * Third transaction tries to use
         * stale version 0.
         */
        staleOrder.transitionTo(
                OrderStatus.CANCELLED
        );

        assertThatThrownBy(
                () ->
                        transactionTemplate
                                .executeWithoutResult(
                                        status -> {

                                            orderRepository
                                                    .saveAndFlush(
                                                            staleOrder
                                                    );
                                        }
                                )
        )
                .isInstanceOf(
                        OptimisticLockingFailureException.class
                );

        /*
         * Fourth transaction verifies the real
         * database state.
         */
        Order finalOrder =
                transactionTemplate.execute(
                        status ->
                                orderRepository
                                        .findById(orderId)
                                        .orElseThrow()
                );

        assertThat(finalOrder.getStatus())
                .isEqualTo(OrderStatus.CONFIRMED);

        assertThat(finalOrder.getVersion())
                .isEqualTo(1L);
    }

    private Order createOrder(UUID customerId) {

        return Order.builder()
                .customerId(customerId)
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private OrderItem createOrderItem(
            Order order,
            UUID productId,
            int quantity,
            BigDecimal unitPrice
    ) {

        BigDecimal subtotal =
                unitPrice.multiply(
                        BigDecimal.valueOf(quantity)
                );

        return OrderItem.builder()
                .order(order)
                .productId(productId)
                .quantity(quantity)
                .unitPrice(unitPrice)
                .subtotal(subtotal)
                .build();
    }
}