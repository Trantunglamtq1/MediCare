package com.medicare.medicationreminders.domain;

import java.util.Set;

public record MedicationReminderActor(long id, Set<String> roles) {
    public MedicationReminderActor {
        roles = Set.copyOf(roles == null ? Set.of() : roles);
    }

    public boolean valid() {
        return id > 0 && roles.equals(Set.of("patient"));
    }
}
