package com.medicare.identity.application.model;

import java.time.Instant;

public record StoredSession(long id, long userId, Instant expiresAt, Instant revokedAt) {}
