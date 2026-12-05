package com.medicare.doctors.adapter.in.web;
import com.medicare.doctors.domain.DoctorFailure;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
@RestControllerAdvice(assignableTypes=DoctorController.class) @Order(0)
public class DoctorExceptionHandler {
 public record ErrorView(String code,String message){}
 @ExceptionHandler(DoctorFailure.class) public ResponseEntity<ErrorView> failure(DoctorFailure failure){int status=switch(failure.getMessage()){case "FORBIDDEN"->403;case "DOCTOR_NOT_FOUND"->404;case "EMAIL_CONFLICT","LICENSE_CONFLICT","INVALID_REFERENCE"->409;default->400;};return ResponseEntity.status(status).body(new ErrorView(failure.getMessage(),status==409?"Doctor conflicts with existing data":status==404?"Doctor not found":status==403?"Access denied":"Invalid request"));}
 @ExceptionHandler(MethodArgumentTypeMismatchException.class)public ResponseEntity<ErrorView> invalid(){return ResponseEntity.badRequest().body(new ErrorView("INVALID_INPUT","Invalid request"));}
}
