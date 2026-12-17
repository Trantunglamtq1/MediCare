package com.medicare.visits.adapter.in.web;

import com.medicare.visits.domain.VisitFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(assignableTypes = VisitHistoryController.class)
@Order(0)
public class VisitHistoryExceptionHandler {
    record Error(String code) {}

    @ExceptionHandler(VisitFailure.class)
    ResponseEntity<Error> handle(VisitFailure e) {
        int status = switch (e.getMessage()) {
            case "FORBIDDEN" -> 403;
            case "NOT_FOUND" -> 404;
            default -> 400;
        };
        return ResponseEntity.status(status).body(new Error(e.getMessage()));
    }
}
