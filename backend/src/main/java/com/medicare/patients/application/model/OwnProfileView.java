package com.medicare.patients.application.model;
public record OwnProfileView(long accountId, long patientId, String patientCode, String email,
                             String fullName, String birthDate, String sex, String phone, String address) {}
