package com.medicare.medicationreminders.adapter.in.web;

import com.medicare.medicationreminders.domain.MedicationReminderFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(assignableTypes = MedicationReminderController.class)
@Order(0)
public class MedicationReminderExceptionHandler {
    public record Error(String code, String message) {}

    @ExceptionHandler(MedicationReminderFailure.class)
    ResponseEntity<Error> handle(MedicationReminderFailure failure) {
        int status = switch (failure.getMessage()) {
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            case "CONFLICT" -> 409;
            default -> 400;
        };
        return ResponseEntity.status(status).body(new Error(failure.getMessage(), switch (status) {
            case 403 -> "Access denied";
            case 404 -> "Medication reminder not found";
            case 409 -> "Medication reminder conflict";
            default -> "Invalid medication reminder request";
        }));
    }
}
