package com.medicare.specialties.adapter.in.web;
import com.medicare.specialties.domain.SpecialtyFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
@RestControllerAdvice(assignableTypes=SpecialtyController.class) @Order(0)
public class SpecialtyExceptionHandler {
 public record ErrorView(String code,String message) {}
 @ExceptionHandler(SpecialtyFailure.class) public ResponseEntity<ErrorView> failure(SpecialtyFailure failure) {
  int status=switch(failure.getMessage()) { case "FORBIDDEN" ->403;case "SPECIALTY_NOT_FOUND"->404;
   case "SPECIALTY_IN_USE","SPECIALTY_CODE_CONFLICT"->409;default->400; };
  String message=switch(status) {case 403->"Access denied";case 404->"Specialty not found";
   case 409->"Specialty conflicts with existing data";default->"Invalid request";};
  return ResponseEntity.status(status).body(new ErrorView(failure.getMessage(),message));
 }
 @ExceptionHandler(MethodArgumentTypeMismatchException.class) public ResponseEntity<ErrorView> type() {
  return ResponseEntity.badRequest().body(new ErrorView("INVALID_INPUT","Invalid request"));
 }
}
