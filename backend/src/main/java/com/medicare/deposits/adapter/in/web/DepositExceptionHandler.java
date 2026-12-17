package com.medicare.deposits.adapter.in.web;

import com.medicare.deposits.domain.DepositFailure;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = {PatientDepositController.class, AdminDepositController.class})
public class DepositExceptionHandler {
    public record ErrorView(String code, String message) {}

    @ExceptionHandler(DepositFailure.class)
    ResponseEntity<ErrorView> handle(DepositFailure failure) {
        String code = failure.getMessage();
        int status = switch (code) {
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            case "CONFLICT", "IDEMPOTENCY_CONFLICT", "ALREADY_PAID", "DEPOSIT_EXPIRED" -> 409;
            default -> 400;
        };
        String message = switch (status) {
            case 403 -> "Access denied";
            case 404 -> "Deposit not found";
            case 409 -> "Deposit conflict";
            default -> "Invalid deposit request";
        };
        return ResponseEntity.status(status).body(new ErrorView(code, message));
    }
}
