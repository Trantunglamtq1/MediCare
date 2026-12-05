package com.medicare.patients.adapter.in.web;
import com.medicare.patients.domain.OwnProfileFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice(assignableTypes = OwnProfileController.class) @Order(0)
public class OwnProfileExceptionHandler {
    public record ErrorView(String code, String message) {}
    @ExceptionHandler(OwnProfileFailure.class) public ResponseEntity<ErrorView> failure(OwnProfileFailure failure) {
        int status = switch (failure.getMessage()) { case "FORBIDDEN" -> 403; case "PROFILE_NOT_FOUND" -> 404; default -> 400; };
        String message = switch (status) { case 403 -> "Access denied"; case 404 -> "Profile not found"; default -> "Invalid request"; };
        return ResponseEntity.status(status).body(new ErrorView(failure.getMessage(), message));
    }
}
