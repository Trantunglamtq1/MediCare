package com.medicare.healthmetrics.adapter.in.web;

import com.medicare.healthmetrics.domain.HealthMetricFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(assignableTypes = HealthMetricController.class)
@Order(0)
public class HealthMetricExceptionHandler {
    public record Error(String code, String message) {}

    @ExceptionHandler(HealthMetricFailure.class)
    ResponseEntity<Error> handle(HealthMetricFailure failure) {
        int status = switch (failure.getMessage()) {
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            case "CONFLICT" -> 409;
            default -> 400;
        };
        return ResponseEntity.status(status).body(new Error(failure.getMessage(), switch (status) {
            case 403 -> "Access denied";
            case 404 -> "Health metric not found";
            case 409 -> "Health metric version conflict";
            default -> "Invalid health metric request";
        }));
    }
}
