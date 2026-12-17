package com.medicare.healthmetrics.domain;

import java.util.Set;

public record HealthMetricActor(long id, Set<String> roles) {
    public HealthMetricActor {
        roles = Set.copyOf(roles == null ? Set.of() : roles);
    }

    public boolean valid() { return id > 0 && roles.equals(Set.of("patient")); }
}
