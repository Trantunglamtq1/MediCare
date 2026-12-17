package com.medicare.identity.application.usecase;

import com.medicare.identity.application.port.out.*;
import com.medicare.identity.domain.*;
import java.time.Clock;

public final class RegisterPatient {
    private final AccountRepository accounts;
    private final PasswordHasher passwords;
    private final Transactions transactions;
    private final AuditTrail audit;
    private final Clock clock;
    public RegisterPatient(AccountRepository accounts, PasswordHasher passwords, Transactions transactions, AuditTrail audit, Clock clock) {
        this.accounts=accounts; this.passwords=passwords; this.transactions=transactions; this.audit=audit; this.clock=clock;
    }
    public Account execute(String email, String fullName, String password) {
        String normalized=Credentials.email(email), name=Credentials.name(fullName);
        Credentials.password(password,true);
        String hash=passwords.hash(password);
        return transactions.required(() -> {
            if(accounts.findByEmail(normalized).isPresent()) throw new IdentityFailure("EMAIL_CONFLICT");
            Account account=accounts.create(normalized,name,hash,"patient",clock.instant().getEpochSecond());
            accounts.createOwnProfile(account);
            audit.append(account.id(),"REGISTER",Long.toString(account.id()));
            return account;
        });
    }
}
