package com.medicare.medicationreminders.application.model;

import java.util.List;

public record MedicationReminderPage(List<MedicationReminderPlan> items, int page, int size, long total) {}
