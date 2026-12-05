package com.medicare.identity;

import com.medicare.identity.application.port.out.*;
import com.medicare.identity.application.usecase.*;
import com.medicare.identity.application.model.*;
import com.medicare.identity.domain.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class IdentityUseCaseTests {
    final AccountRepository accounts=mock(AccountRepository.class);
    final PasswordHasher passwords=mock(PasswordHasher.class);
    final SessionRepository sessions=mock(SessionRepository.class);
    final TokenProvider tokens=mock(TokenProvider.class);
    final AuditTrail audit=mock(AuditTrail.class);
    final Transactions transactions=new Transactions() { public <T>T required(Supplier<T> work) { return work.get(); } };
    final Clock clock=Clock.fixed(Instant.parse("2026-12-03T00:00:00Z"),ZoneOffset.UTC);

    @Test void registerNormalizesAndAlwaysCreatesPatient() {
        var account=new Account(1,"test@example.com","Name","encoded","active",Set.of("patient"));
        when(passwords.hash("password-12345")).thenReturn("encoded");
        when(accounts.create("test@example.com","Name","encoded","patient",clock.instant().getEpochSecond())).thenReturn(account);
        assertThat(new RegisterPatient(accounts,passwords,transactions,audit,clock).execute(" TEST@EXAMPLE.COM "," Name ","password-12345")).isEqualTo(account);
        verify(accounts).createOwnProfile(account); verify(audit).append(1,"REGISTER","1");
    }
    @Test void rejectsInvalidRegistrationAndDuplicateBeforeWriting() {
        var register=new RegisterPatient(accounts,passwords,transactions,audit,clock);
        assertThatThrownBy(()->register.execute("bad","N","password-12345")).isInstanceOf(IdentityFailure.class);
        assertThatThrownBy(()->register.execute("a@example.com"," ","password-12345")).isInstanceOf(IdentityFailure.class);
        assertThatThrownBy(()->register.execute("a@example.com","N","short")).isInstanceOf(IdentityFailure.class);
        when(accounts.findByEmail("a@example.com")).thenReturn(Optional.of(new Account(1,"a@example.com","N","hash","active",Set.of("patient"))));
        assertThatThrownBy(()->register.execute("a@example.com","N","password-12345")).hasMessage("EMAIL_CONFLICT");
        verify(accounts,never()).create(anyString(),anyString(),any(),anyString(),anyLong());
    }
    @Test void exactExpiryAndRevocationRejectWithoutReadingAccount() {
        when(tokens.digest(anyString())).thenReturn("digest");
        var authenticate=new Authenticate(accounts,sessions,tokens,clock);
        when(sessions.findByDigest("digest")).thenReturn(Optional.of(new StoredSession(1,1,clock.instant(),null)));
        assertThatThrownBy(()->authenticate.execute("a".repeat(43))).hasMessage("UNAUTHORIZED");
        when(sessions.findByDigest("digest")).thenReturn(Optional.of(new StoredSession(1,1,clock.instant().plusSeconds(60),clock.instant())));
        assertThatThrownBy(()->authenticate.execute("a".repeat(43))).hasMessage("UNAUTHORIZED");
        verifyNoInteractions(accounts);
    }
    @Test void disabledAndUnsupportedRolesCannotLoginAndTtlIsBounded() {
        assertThat(new Account(1,"a","N","hash","disabled",Set.of("admin")).canLogin()).isFalse();
        assertThat(new Account(1,"a","N","hash","active",Set.of("staff")).canLogin()).isFalse();
        assertThat(new Account(1,"a","N","hash","active",Set.of()).canLogin()).isFalse();
        assertThatThrownBy(()->new Login(accounts,sessions,passwords,tokens,mock(LoginThrottle.class),transactions,audit,clock,Duration.ofSeconds(59))).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void logoutRejectsWrongOwnershipWithoutAuditAndPassesPlainActorToPort() {
        var identity=new SessionIdentity(1,"patient@example.com","Name",Set.of("patient"),clock.instant().plusSeconds(300),10);
        var logout=new Logout(sessions,audit,transactions,clock);
        when(sessions.revoke(10,1,clock.instant())).thenReturn(false);
        assertThatThrownBy(()->logout.execute(identity)).hasMessage("UNAUTHORIZED");
        verifyNoInteractions(audit);
        when(sessions.revoke(10,1,clock.instant())).thenReturn(true);
        logout.execute(identity);verify(audit).append(1,"LOGOUT","10");
    }
}
