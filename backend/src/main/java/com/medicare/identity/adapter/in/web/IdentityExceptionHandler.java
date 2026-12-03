package com.medicare.identity.adapter.in.web;

import com.medicare.identity.domain.IdentityFailure;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;

@RestControllerAdvice
public class IdentityExceptionHandler {
    public record ErrorView(String code,String message) {}
    @ExceptionHandler(IdentityFailure.class) public ResponseEntity<ErrorView> identity(IdentityFailure failure) {
        int status=switch(failure.code()) {
            case "EMAIL_CONFLICT" -> 409;
            case "UNAUTHORIZED","INVALID_CREDENTIALS" -> 401;
            case "LOGIN_LIMITED" -> 429;
            default -> 400;
        };
        String message=switch(status) { case 401 -> "Authentication failed"; case 409 -> "Email already registered";
            case 429 -> "Login temporarily limited"; default -> "Invalid request"; };
        var response=ResponseEntity.status(status);
        if(status==429) response.header("Retry-After",Long.toString(failure.retryAfter()));
        return response.body(new ErrorView(failure.code(),message));
    }
    @ExceptionHandler(HttpMessageNotReadableException.class) public ResponseEntity<ErrorView> invalid() {
        return ResponseEntity.badRequest().body(new ErrorView("INVALID_INPUT","Invalid request"));
    }
    @ExceptionHandler(NoResourceFoundException.class) public ResponseEntity<ErrorView> missing() {
        return ResponseEntity.status(404).body(new ErrorView("NOT_FOUND","Resource not found"));
    }
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class) public ResponseEntity<ErrorView> method() {
        return ResponseEntity.status(405).body(new ErrorView("METHOD_NOT_ALLOWED","Method not allowed"));
    }
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class) public ResponseEntity<ErrorView> media() {
        return ResponseEntity.status(415).body(new ErrorView("UNSUPPORTED_MEDIA_TYPE","Unsupported media type"));
    }
    @ExceptionHandler(Exception.class) public ResponseEntity<ErrorView> internal() {
        return ResponseEntity.internalServerError().body(new ErrorView("INTERNAL_ERROR","Request could not be completed"));
    }
}
