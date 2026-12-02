package com.smartorderlogistics.logisticsservice.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.smartorderlogistics.logisticsservice.entity.Shipment;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void handleResourceNotFound_shouldReturn404() {

        ResourceNotFoundException exception =
                new ResourceNotFoundException(
                        "Shipment not found"
                );

        ResponseEntity<Map<String, Object>> response =
                handler.handleNotFound(exception);

        assertEquals(
                HttpStatus.NOT_FOUND,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                404,
                response.getBody().get("status")
        );

        assertEquals(
                "Not Found",
                response.getBody().get("error")
        );

        assertEquals(
                "Shipment not found",
                response.getBody().get("message")
        );
    }

    @Test
    void handleResourceConflict_shouldReturn409() {

        ResourceConflictException exception =
                new ResourceConflictException(
                        "Shipment already exists"
                );

        ResponseEntity<Map<String, Object>> response =
                handler.handleConflict(exception);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                409,
                response.getBody().get("status")
        );

        assertEquals(
                "Conflict",
                response.getBody().get("error")
        );

        assertEquals(
                "Shipment already exists",
                response.getBody().get("message")
        );
    }

    @Test
    void handleBusinessException_shouldReturn409() {

        BusinessException exception =
                new BusinessException(
                        "Invalid shipment status transition"
                );

        ResponseEntity<Map<String, Object>> response =
                handler.handleBusinessException(exception);

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                409,
                response.getBody().get("status")
        );

        assertEquals(
                "Business Rule Violation",
                response.getBody().get("error")
        );

        assertEquals(
                "Invalid shipment status transition",
                response.getBody().get("message")
        );
    }

    @Test
    void handleIllegalArgument_shouldReturn400() {

        IllegalArgumentException exception =
                new IllegalArgumentException(
                        "Invalid argument"
                );

        ResponseEntity<Map<String, Object>> response =
                handler.handleIllegalArgument(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                400,
                response.getBody().get("status")
        );

        assertEquals(
                "Bad Request",
                response.getBody().get("error")
        );

        assertEquals(
                "Invalid argument",
                response.getBody().get("message")
        );
    }

    @Test
    void handleOptimisticLockingFailure_shouldReturn409() {

        ObjectOptimisticLockingFailureException exception =
                new ObjectOptimisticLockingFailureException(
                        Shipment.class,
                        "shipment-id"
                );

        ResponseEntity<Map<String, Object>> response =
                handler.handleOptimisticLockingFailure(
                        exception
                );

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                409,
                response.getBody().get("status")
        );

        assertEquals(
                "Concurrent Modification",
                response.getBody().get("error")
        );

        assertEquals(
                "The shipment was modified by another request. "
                        + "Please retrieve the latest shipment state "
                        + "and retry the operation.",
                response.getBody().get("message")
        );
    }

    @Test
    void handleDataIntegrityViolation_shouldReturn409() {

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Duplicate order"
                );

        ResponseEntity<Map<String, Object>> response =
                handler.handleDataIntegrityViolation(
                        exception
                );

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertEquals(
                409,
                response.getBody().get("status")
        );

        assertEquals(
                "Data Conflict",
                response.getBody().get("error")
        );

        assertEquals(
                "The requested operation conflicts with existing data.",
                response.getBody().get("message")
        );
    }
}