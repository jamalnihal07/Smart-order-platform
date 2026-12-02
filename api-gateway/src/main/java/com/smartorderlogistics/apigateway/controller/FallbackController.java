package com.smartorderlogistics.apigateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
public class FallbackController {

    @GetMapping("/fallback/order")
    public ResponseEntity<Map<String, Object>> orderServiceFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                        Map.of(
                                "status", 503,
                                "message",
                                "Order Service is temporarily unavailable",
                                "service",
                                "order-service",
                                "timestamp",
                                Instant.now().toString()
                        )
                );
    }

    @GetMapping("/fallback/payment")
    public ResponseEntity<Map<String, Object>> paymentServiceFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                        Map.of(
                                "status", 503,
                                "message",
                                "Payment Service is temporarily unavailable",
                                "service",
                                "payment-service",
                                "timestamp",
                                Instant.now().toString()
                        )
                );
    }

    @GetMapping("/fallback/inventory")
    public ResponseEntity<Map<String, Object>> inventoryServiceFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                        Map.of(
                                "status", 503,
                                "message",
                                "Inventory Service is temporarily unavailable",
                                "service",
                                "inventory-service",
                                "timestamp",
                                Instant.now().toString()
                        )
                );
    }

    @GetMapping("/fallback/product")
    public ResponseEntity<Map<String, Object>> productServiceFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                        Map.of(
                                "status", 503,
                                "message",
                                "Product Service is temporarily unavailable",
                                "service",
                                "product-service",
                                "timestamp",
                                Instant.now().toString()
                        )
                );
    }

    @GetMapping("/fallback/user")
    public ResponseEntity<Map<String, Object>> userServiceFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                        Map.of(
                                "status", 503,
                                "message",
                                "User Service is temporarily unavailable",
                                "service",
                                "user-service",
                                "timestamp",
                                Instant.now().toString()
                        )
                );
    }

    @GetMapping("/fallback/logistics")
    public ResponseEntity<Map<String, Object>> logisticsServiceFallback() {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(
                        Map.of(
                                "status", 503,
                                "message",
                                "Logistics Service is temporarily unavailable",
                                "service",
                                "logistics-service",
                                "timestamp",
                                Instant.now().toString()
                        )
                );
    }
}