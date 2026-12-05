package com.medicare.patients;

import com.medicare.identity.application.port.in.AccountAdministration;
import com.medicare.patients.application.model.*;
import com.medicare.patients.application.port.out.*;
import com.medicare.patients.application.usecase.*;
import com.medicare.patients.domain.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OwnProfileUseCaseTests {
    final OwnProfileRepository repo = mock(OwnProfileRepository.class);
    final OwnProfileAudit audit = mock(OwnProfileAudit.class);
    final AccountAdministration accounts = mock(AccountAdministration.class);
    final PatientTransactions tx = new PatientTransactions() { public <T> T required(Supplier<T> work) { return work.get(); } };
    final Clock clock = Clock.fixed(Instant.parse("2026-12-05T00:00:00Z"), ZoneOffset.UTC);
    final OwnProfileActor patient = new OwnProfileActor(7, Set.of("patient"));
    final OwnProfileView view = new OwnProfileView(7, 22, "PT-22", "p@example.com", "Old Name", null, "unknown", null, null);
    UpdateOwnProfile update() { return new UpdateOwnProfile(repo, tx, audit, accounts, clock); }

    @Test void patientOnlyRoleIsRequiredBeforeDataAccess() {
        for (Set<String> roles : List.of(Set.of("doctor"), Set.of("admin"), Set.of("patient", "admin"))) {
            var actor = new OwnProfileActor(7, roles);
            assertThatThrownBy(() -> new GetOwnProfile(repo, tx).execute(actor)).hasMessage("FORBIDDEN");
            assertThatThrownBy(() -> update().execute(actor, new OwnProfilePatch(Set.of("fullName"), "New", null, null, null, null))).hasMessage("FORBIDDEN");
        }
        verifyNoInteractions(repo, audit, accounts);
    }
    @Test void noOwnProfileNeverCreatesOrModifiesAnother() {
        assertThatThrownBy(() -> new GetOwnProfile(repo, tx).execute(patient)).hasMessage("PROFILE_NOT_FOUND");
        assertThatThrownBy(() -> update().execute(patient, new OwnProfilePatch(Set.of("fullName"), "New", null, null, null, null))).hasMessage("PROFILE_NOT_FOUND");
        verify(repo, times(2)).findByAccountId(7);
        verifyNoMoreInteractions(repo);
        verifyNoInteractions(audit, accounts);
    }
    @Test void patchMergesOmittedFieldsAndUsesPublicAccountBoundary() {
        when(repo.findByAccountId(7)).thenReturn(Optional.of(view));
        update().execute(patient, new OwnProfilePatch(Set.of("fullName", "birthDate", "phone"), " New Name ", "2000-02-29", null, " 0123 ", null));
        verify(repo).update(7, "New Name", "2000-02-29", "unknown", "0123", null);
        verify(accounts).updateContact(7, "New Name", "0123");
        verify(audit).append(7, 22);
    }
    @Test void invalidPatchCannotWrite() {
        when(repo.findByAccountId(7)).thenReturn(Optional.of(view));
        for (String date : List.of("2026-02-30", "2027-01-01", "2000-1-1", "not-a-date"))
            assertThatThrownBy(() -> update().execute(patient, new OwnProfilePatch(Set.of("birthDate"), null, date, null, null, null))).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> update().execute(patient, new OwnProfilePatch(Set.of("sex"), null, null, null, null, null))).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> update().execute(patient, new OwnProfilePatch(Set.of("accountId"), null, null, null, null, null))).hasMessage("INVALID_INPUT");
        verify(repo, never()).update(anyLong(), any(), any(), any(), any(), any());
        verifyNoInteractions(accounts, audit);
    }
}
