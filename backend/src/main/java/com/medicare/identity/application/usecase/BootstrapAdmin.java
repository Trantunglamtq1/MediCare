package com.medicare.identity.application.usecase;

import com.medicare.identity.application.port.out.*;
import com.medicare.identity.domain.*;
import java.time.Clock;

public final class BootstrapAdmin {
    private final AccountRepository accounts; private final PasswordHasher passwords; private final Transactions transactions; private final AuditTrail audit; private final Clock clock;
    public BootstrapAdmin(AccountRepository accounts, PasswordHasher passwords, Transactions transactions, AuditTrail audit, Clock clock) {
        this.accounts=accounts; this.passwords=passwords; this.transactions=transactions; this.audit=audit; this.clock=clock;
    }
    public void execute(String email, String name, String password) {
        String normalized=Credentials.email(email), fullName=Credentials.name(name); Credentials.password(password,true);
        if(accounts.hasAdmin()) return;
        String hash=passwords.hash(password);
        transactions.required(() -> {
            if(accounts.hasAdmin()) return null;
            if(accounts.findByEmail(normalized).isPresent()) throw new IdentityFailure("BOOTSTRAP_CONFLICT");
            Account account=accounts.create(normalized,fullName,hash,"admin",clock.instant().getEpochSecond());
            audit.append(account.id(),"BOOTSTRAP_ADMIN",Long.toString(account.id())); return null;
        });
    }
}
