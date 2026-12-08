package com.medicare.patientresults.application.model;

import java.util.List;

public record PatientMedicalRecordPage(List<PatientMedicalRecord> items, int page, int size, long total) {
    public PatientMedicalRecordPage {
        items = List.copyOf(items);
    }
}
