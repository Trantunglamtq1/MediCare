package com.medicare.patients.domain;
import java.util.Set;
public record OwnProfileActor(long id, Set<String> roles) {
    public OwnProfileActor { roles = Set.copyOf(roles); }
    public boolean isPatientOnly() { return id > 0 && roles.equals(Set.of("patient")); }
}
