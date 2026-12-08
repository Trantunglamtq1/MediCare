package com.medicare.patientresults.adapter.in.web;

import com.medicare.patientresults.domain.PatientResultsFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = PatientMedicalResultsController.class)
@Order(0)
public class PatientResultsExceptionHandler {
    public record ErrorView(String code, String message) {}

    @ExceptionHandler(PatientResultsFailure.class)
    ResponseEntity<ErrorView> failure(PatientResultsFailure failure) {
        int status = switch (failure.getMessage()) {
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            default -> 400;
        };
        String message = status == 403 ? "Access denied" : status == 404 ? "Medical result not found" : "Invalid request";
        return ResponseEntity.status(status).body(new ErrorView(failure.getMessage(), message));
    }
}
