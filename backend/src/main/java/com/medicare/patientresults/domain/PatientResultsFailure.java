package com.medicare.patientresults.domain;

public final class PatientResultsFailure extends RuntimeException {
    public PatientResultsFailure(String code) {
        super(code);
    }
}
