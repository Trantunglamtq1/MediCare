package com.medicare.followup.domain;

import java.util.Set;

public record DoctorActor(long id, Set<String> roles) {
    public DoctorActor {
        roles = Set.copyOf(roles == null ? Set.of() : roles);
    }

    public boolean valid() {
        return id > 0 && roles.equals(Set.of("doctor"));
    }
}
