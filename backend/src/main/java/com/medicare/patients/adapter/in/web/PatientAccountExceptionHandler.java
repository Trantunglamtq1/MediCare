package com.medicare.patients.adapter.in.web;

import com.medicare.patients.domain.PatientAccountFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = PatientAccountController.class) @Order(0)
public class PatientAccountExceptionHandler {
    public record ErrorView(String code, String message) {}
    @ExceptionHandler(PatientAccountFailure.class) public ResponseEntity<ErrorView> failure(PatientAccountFailure failure) {
        int status = switch (failure.getMessage()) { case "FORBIDDEN" -> 403; case "PATIENT_ACCOUNT_NOT_FOUND" -> 404; default -> 400; };
        String message = switch (status) { case 403 -> "Access denied"; case 404 -> "Patient account not found"; default -> "Invalid request"; };
        return ResponseEntity.status(status).body(new ErrorView(failure.getMessage(), message));
    }
    @ExceptionHandler(MethodArgumentTypeMismatchException.class) public ResponseEntity<ErrorView> invalid() {
        return ResponseEntity.badRequest().body(new ErrorView("INVALID_INPUT", "Invalid request"));
    }
}
