package com.medicare.patientresults.application.model;

import java.util.List;

public record PatientPrescriptionPage(List<PatientPrescription> items, int page, int size, long total) {
    public PatientPrescriptionPage {
        items = List.copyOf(items);
    }
}
