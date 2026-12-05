package com.medicare.identity.application.usecase;

import com.medicare.identity.application.model.*;
import com.medicare.identity.application.port.out.*;
import com.medicare.identity.domain.*;
import java.time.Clock;

public final class Authenticate {
    private final AccountRepository accounts; private final SessionRepository sessions; private final TokenProvider tokens; private final Clock clock;
    public Authenticate(AccountRepository accounts, SessionRepository sessions, TokenProvider tokens, Clock clock) {
        this.accounts=accounts; this.sessions=sessions; this.tokens=tokens; this.clock=clock;
    }
    public SessionIdentity execute(String token) {
        if(token==null || !token.matches("[A-Za-z0-9_-]{43}")) throw new IdentityFailure("UNAUTHORIZED");
        StoredSession session=sessions.findByDigest(tokens.digest(token)).orElseThrow(() -> new IdentityFailure("UNAUTHORIZED"));
        if(session.revokedAt()!=null || !clock.instant().isBefore(session.expiresAt())) throw new IdentityFailure("UNAUTHORIZED");
        Account account=accounts.findById(session.userId()).filter(Account::canLogin).orElseThrow(() -> new IdentityFailure("UNAUTHORIZED"));
        return new SessionIdentity(account.id(),account.email(),account.fullName(),account.roles(),session.expiresAt(),session.id());
    }
}
