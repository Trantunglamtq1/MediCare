package com.medicare.patientresults.application.model;

public record PatientMedicalRecord(long id, long appointmentId, long doctorId, String status,
                                   String chiefComplaint, String examinationNotes, String treatmentNotes,
                                   String diagnosisNotes, String observationsNotes, long createdAt) {}
