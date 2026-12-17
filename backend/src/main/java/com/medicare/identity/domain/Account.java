package com.medicare.identity.domain;

import java.util.Set;

public record Account(long id, String email, String fullName, String passwordHash, String status, Set<String> roles) {
    public Account { roles = Set.copyOf(roles); }
    public boolean canLogin() {
        return "active".equals(status) && !roles.isEmpty()
                && Set.of("admin", "doctor", "patient").containsAll(roles);
    }
    @Override public String toString() { return "Account[id=" + id + "]"; }
}
