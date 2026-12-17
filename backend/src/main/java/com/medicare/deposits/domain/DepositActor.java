package com.medicare.deposits.domain;

import java.util.Set;

public record DepositActor(long id, Set<String> roles) {
    public DepositActor {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }

    public boolean isPatientOnly() {
        return id > 0 && roles.equals(Set.of("patient"));
    }

    public boolean isAdmin() {
        return id > 0 && roles.contains("admin");
    }
}
