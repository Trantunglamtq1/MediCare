package com.medicare.reminders.domain;

import java.util.Set;

public record ReminderActor(long id, Set<String> roles) {
    public ReminderActor {
        roles = Set.copyOf(roles == null ? Set.of() : roles);
    }

    public boolean valid() {
        return id > 0 && roles.equals(Set.of("patient"));
    }
}
