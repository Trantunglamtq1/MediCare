package com.medicare.identity.application.usecase;

import com.medicare.identity.application.model.*;
import com.medicare.identity.application.port.out.*;
import com.medicare.identity.domain.*;
import java.time.*;

public final class Login {
    private final AccountRepository accounts;
    private final SessionRepository sessions;
    private final PasswordHasher passwords;
    private final TokenProvider tokens;
    private final LoginThrottle throttle;
    private final Transactions transactions;
    private final AuditTrail audit;
    private final Clock clock;
    private final Duration ttl;
    private final String dummyHash;
    public Login(AccountRepository accounts, SessionRepository sessions, PasswordHasher passwords, TokenProvider tokens,
                 LoginThrottle throttle, Transactions transactions, AuditTrail audit, Clock clock, Duration ttl) {
        if(ttl.toSeconds()<60 || ttl.toSeconds()>86400) throw new IllegalArgumentException("Session TTL must be 60..86400 seconds");
        this.accounts=accounts; this.sessions=sessions; this.passwords=passwords; this.tokens=tokens; this.throttle=throttle;
        this.transactions=transactions; this.audit=audit; this.clock=clock; this.ttl=ttl;
        this.dummyHash=passwords.hash("timing-only-unusable-password");
    }
    public LoginResult execute(String email, String password) {
        String normalized=Credentials.email(email); Credentials.password(password,false);
        throttle.reserve(normalized);
        var account=accounts.findByEmail(normalized);
        boolean matches=passwords.matches(password,account.map(Account::passwordHash).orElse(dummyHash));
        if(account.isEmpty() || !matches || !account.get().canLogin()) throw new IdentityFailure("INVALID_CREDENTIALS");
        Account verified=account.get();
        String token=tokens.generate(), digest=tokens.digest(token);
        return transactions.required(() -> {
            Account current=accounts.findById(verified.id()).orElseThrow(() -> new IdentityFailure("INVALID_CREDENTIALS"));
            if(!current.canLogin() || !current.passwordHash().equals(verified.passwordHash())) throw new IdentityFailure("INVALID_CREDENTIALS");
            Instant now=Instant.ofEpochSecond(clock.instant().getEpochSecond()), expiry=now.plus(ttl);
            StoredSession session=sessions.create(current.id(),digest,now,expiry);
            audit.append(current.id(),"LOGIN",Long.toString(session.id()));
            return new LoginResult(token,new SessionIdentity(current.id(),current.email(),current.fullName(),current.roles(),expiry,session.id()));
        });
    }
}
