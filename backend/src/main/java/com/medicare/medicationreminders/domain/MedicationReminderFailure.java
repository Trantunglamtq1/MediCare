package com.medicare.medicationreminders.domain;

public final class MedicationReminderFailure extends RuntimeException {
    public MedicationReminderFailure(String code) { super(code); }
}
