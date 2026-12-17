package com.medicare.discovery.adapter.in.web;
import com.medicare.discovery.domain.DiscoveryFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
@RestControllerAdvice(assignableTypes = DiscoveryController.class) @Order(0)
public class DiscoveryExceptionHandler {
    public record ErrorView(String code, String message) {}
    @ExceptionHandler(DiscoveryFailure.class) public ResponseEntity<ErrorView> failure(DiscoveryFailure failure) {
        int status = switch (failure.getMessage()) { case "FORBIDDEN" -> 403; case "DOCTOR_NOT_FOUND" -> 404; default -> 400; };
        String message = switch (status) { case 403 -> "Access denied"; case 404 -> "Doctor not found"; default -> "Invalid request"; };
        return ResponseEntity.status(status).body(new ErrorView(failure.getMessage(), message));
    }
    @ExceptionHandler(MethodArgumentTypeMismatchException.class) public ResponseEntity<ErrorView> invalid() {
        return ResponseEntity.badRequest().body(new ErrorView("INVALID_INPUT", "Invalid request"));
    }
}
