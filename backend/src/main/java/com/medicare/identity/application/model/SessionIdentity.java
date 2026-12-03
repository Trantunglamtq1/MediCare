package com.medicare.identity.application.model;

import java.time.Instant;
import java.util.Set;

public record SessionIdentity(long id, String email, String fullName, Set<String> roles, Instant expiresAt, long sessionId) {
    public SessionIdentity { roles = Set.copyOf(roles); }
}
