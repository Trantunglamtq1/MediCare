package com.medicare.followup.adapter.in.web;

import com.medicare.followup.domain.FollowUpFailure;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(assignableTypes = FollowUpController.class)
public class FollowUpExceptionHandler {
    record Error(String code) {}

    @ExceptionHandler(FollowUpFailure.class)
    ResponseEntity<Error> handle(FollowUpFailure e) {
        int status = switch (e.getMessage()) {
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            case "CONFLICT" -> 409;
            default -> 400;
        };
        return ResponseEntity.status(status).body(new Error(e.getMessage()));
    }
}
