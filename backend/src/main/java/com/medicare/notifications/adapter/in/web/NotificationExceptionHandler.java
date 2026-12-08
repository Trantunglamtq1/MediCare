package com.medicare.notifications.adapter.in.web;

import com.medicare.notifications.domain.NotificationFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = NotificationController.class)
@Order(0)
public class NotificationExceptionHandler {
    public record ErrorView(String code, String message) {}

    @ExceptionHandler(NotificationFailure.class)
    ResponseEntity<ErrorView> failure(NotificationFailure failure) {
        int status = switch (failure.getMessage()) {
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            case "CONFLICT" -> 409;
            default -> 400;
        };
        String message = status == 403 ? "Access denied" : status == 404 ? "Notification resource not found" : "Invalid notification request";
        return ResponseEntity.status(status).body(new ErrorView(failure.getMessage(), message));
    }
}
