package com.medicare.identity.application.usecase;

import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.identity.application.port.out.*;
import com.medicare.identity.domain.IdentityFailure;
import java.time.Clock;

public final class Logout {
    private final SessionRepository sessions; private final AuditTrail audit; private final Transactions transactions; private final Clock clock;
    public Logout(SessionRepository sessions, AuditTrail audit, Transactions transactions, Clock clock) {
        this.sessions=sessions; this.audit=audit; this.transactions=transactions; this.clock=clock;
    }
    public void execute(SessionIdentity identity) {
        transactions.required(() -> {
            if(!sessions.revoke(identity.sessionId(),identity.id(),clock.instant())) throw new IdentityFailure("UNAUTHORIZED");
            audit.append(identity.id(),"LOGOUT",Long.toString(identity.sessionId())); return null;
        });
    }
}
