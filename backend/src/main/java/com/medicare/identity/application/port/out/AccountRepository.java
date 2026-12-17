package com.medicare.identity.application.port.out;

import com.medicare.identity.domain.Account;
import java.util.Optional;

public interface AccountRepository {
    Optional<Account> findByEmail(String email);
    Optional<Account> findById(long id);
    boolean hasAdmin();
    Account create(String email, String fullName, String hash, String role, long createdAt);
    void createOwnProfile(Account account);
}
