package com.medicare.identity;

import com.medicare.identity.adapter.out.security.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class CryptoTests {
    @Test void saltedHashesVerifyAndFailClosed() {
        var hasher=new Pbkdf2PasswordHasher();
        String password="  synthetic-password-123  ", hash=hasher.hash(password);
        assertThat(hash).startsWith("pbkdf2-sha256$600000$").doesNotContain(password);
        assertThat(hasher.hash(password)).isNotEqualTo(hash);
        assertThat(hasher.matches(password,hash)).isTrue();
        assertThat(hasher.matches(password.trim(),hash)).isFalse();
        for(String invalid:new String[]{"bad", "pbkdf2-sha256$999999999$AA$AA", "pbkdf2-sha256$600000$?$?", "pbkdf2-sha256$600000$AA$AA"})
            assertThat(hasher.matches(password,invalid)).isFalse();
        assertThat(hasher.matches(password,null)).isFalse();
    }
    @Test void tokensHaveEntropyAndOnlyDigestIsStable() {
        var tokens=new SecureTokenProvider(); String first=tokens.generate();
        assertThat(first).matches("[A-Za-z0-9_-]{43}").isNotEqualTo(tokens.generate());
        assertThat(tokens.digest(first)).matches("[0-9a-f]{64}").isEqualTo(tokens.digest(first));
        assertThat(tokens.digest(first)).isNotEqualTo(tokens.digest(tokens.generate()));
    }
}
