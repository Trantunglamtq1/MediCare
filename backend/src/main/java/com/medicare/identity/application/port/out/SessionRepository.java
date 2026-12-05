package com.medicare.identity.application.port.out;

import com.medicare.identity.application.model.StoredSession;
import java.time.Instant;
import java.util.Optional;

public interface SessionRepository {
    StoredSession create(long userId, String digest, Instant createdAt, Instant expiresAt);
    Optional<StoredSession> findByDigest(String digest);
    boolean revoke(long sessionId, long userId, Instant now);
}
