package com.medicare.discovery.domain;
import java.util.Set;
public record SearchActor(long id, Set<String> roles) {
    public SearchActor { roles = Set.copyOf(roles); }
    public boolean isPatientOnly() { return id > 0 && roles.equals(Set.of("patient")); }
}
