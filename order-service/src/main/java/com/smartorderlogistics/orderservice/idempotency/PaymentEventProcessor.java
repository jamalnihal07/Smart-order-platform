package com.smartorderlogistics.orderservice.idempotency;

import com.smartorderlogistics.orderservice.entity.Order;
import com.smartorderlogistics.orderservice.entity.OrderStatus;
import com.smartorderlogistics.orderservice.event.PaymentEvent;
import com.smartorderlogistics.orderservice.exception.OrderNotFoundException;
import com.smartorderlogistics.orderservice.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class PaymentEventProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentEventProcessor.class);

    private final ProcessedEventRepository processedEventRepository;
    private final OrderRepository orderRepository;

    public PaymentEventProcessor(
            ProcessedEventRepository processedEventRepository,
            OrderRepository orderRepository) {

        this.processedEventRepository =
                processedEventRepository;

        this.orderRepository =
                orderRepository;
    }

    @Transactional
    public boolean process(PaymentEvent event) {

        Instant now = Instant.now();

        int insertedRows =
                processedEventRepository.tryMarkProcessed(
                        UUID.randomUUID(),
                        event.eventId(),
                        event.eventType(),
                        event.orderId(),
                        now,
                        now
                );

        if (insertedRows == 0) {

            log.info(
                    "Payment event already processed. " +
                    "eventId={}, eventType={}, orderId={}",
                    event.eventId(),
                    event.eventType(),
                    event.orderId()
            );

            return false;
        }

        switch (event.eventType()) {

            case PaymentEvent.PAYMENT_INITIATED -> {

                handlePaymentInitiated(event);
            }

            case PaymentEvent.PAYMENT_COMPLETED -> {

                handlePaymentCompleted(event);
            }

            case PaymentEvent.PAYMENT_FAILED -> {

                handlePaymentFailed(event);
            }

            default -> {

                throw new IllegalArgumentException(
                        "Unsupported payment event type: "
                                + event.eventType()
                );
            }
        }

        return true;
    }

    private void handlePaymentInitiated(
            PaymentEvent event) {

        log.info(
                "Handling PaymentInitiated. " +
                "orderId={}, paymentId={}",
                event.orderId(),
                event.paymentId()
        );
    }

    private void handlePaymentCompleted(
            PaymentEvent event) {

        Order order =
                findOrder(event.orderId());

        OrderStatus currentStatus =
                order.getStatus();

        order.transitionTo(OrderStatus.CONFIRMED);

        log.info(
                "Payment completed and order confirmed. " +
                "orderId={}, paymentId={}, " +
                "previousOrderStatus={}, newOrderStatus={}",
                event.orderId(),
                event.paymentId(),
                currentStatus,
                order.getStatus()
        );
    }

    private void handlePaymentFailed(
            PaymentEvent event) {

        Order order =
                findOrder(event.orderId());

        OrderStatus currentStatus =
                order.getStatus();

        order.transitionTo(OrderStatus.CANCELLED);

        log.info(
                "Payment failed and order cancelled. " +
                "orderId={}, paymentId={}, " +
                "failureCode={}, previousOrderStatus={}, " +
                "newOrderStatus={}",
                event.orderId(),
                event.paymentId(),
                event.payload().failureCode(),
                currentStatus,
                order.getStatus()
        );
    }

    private Order findOrder(UUID orderId) {

        return orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new OrderNotFoundException(orderId)
                );
    }
}