package com.medicare.reminders.application.model;

import java.util.List;

public record ReminderReconciliation(List<ReminderCandidate> due, List<String> cancelledKeys) {
    public ReminderReconciliation {
        due = List.copyOf(due);
        cancelledKeys = List.copyOf(cancelledKeys);
    }
}
