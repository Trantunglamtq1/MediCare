package com.medicare.notifications.domain;

import java.util.Set;

public record NotificationActor(long id, Set<String> roles) {
    public NotificationActor {
        roles = Set.copyOf(roles);
    }

    public boolean valid() {
        return id > 0 && roles.equals(Set.of("patient"));
    }
}
