package com.medicare.patients.application.model;
public record PatientAccountView(long id,String email,String fullName,String phone,String status,Long patientId,String patientCode){}
