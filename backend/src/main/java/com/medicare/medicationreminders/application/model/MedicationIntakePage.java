package com.medicare.medicationreminders.application.model;

import java.util.List;

public record MedicationIntakePage(List<MedicationIntake> items, int page, int size, long total) {}
