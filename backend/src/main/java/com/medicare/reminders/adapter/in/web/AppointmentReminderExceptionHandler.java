package com.medicare.reminders.adapter.in.web;

import com.medicare.reminders.domain.ReminderFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(assignableTypes = AppointmentReminderController.class)
@Order(0)
public class AppointmentReminderExceptionHandler {
    public record Error(String code, String message) {}

    @ExceptionHandler(ReminderFailure.class)
    ResponseEntity<Error> handle(ReminderFailure failure) {
        int status = switch (failure.getMessage()) {
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            case "CONFLICT" -> 409;
            default -> 400;
        };
        return ResponseEntity.status(status).body(new Error(failure.getMessage(), switch (status) {
            case 403 -> "Access denied";
            case 404 -> "Reminder not found";
            case 409 -> "Reminder conflict";
            default -> "Invalid reminder request";
        }));
    }
}
