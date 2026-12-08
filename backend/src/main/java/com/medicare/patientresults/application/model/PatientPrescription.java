package com.medicare.patientresults.application.model;

import java.util.List;

public record PatientPrescription(long id, String code, long encounterId, String status, String notes,
                                  long createdAt, List<Item> items) {
    public PatientPrescription {
        items = List.copyOf(items);
    }

    public record Item(long id, long medicationId, String medicationCode, String medicationName,
                       String doseText, String route, String frequencyText, int durationDays,
                       long quantity, String instructions) {}
}
