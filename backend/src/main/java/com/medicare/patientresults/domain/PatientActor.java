package com.medicare.patientresults.domain;

import java.util.Set;

public record PatientActor(long id, Set<String> roles) {
    public PatientActor {
        roles = Set.copyOf(roles);
    }

    public boolean valid() {
        return id > 0 && roles.equals(Set.of("patient"));
    }
}
