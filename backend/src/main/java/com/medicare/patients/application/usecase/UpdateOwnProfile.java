package com.medicare.patients.application.usecase;
import com.medicare.identity.application.port.in.AccountAdministration;
import com.medicare.patients.application.model.*;
import com.medicare.patients.application.port.out.*;
import com.medicare.patients.domain.*;
import java.time.Clock;
import java.util.Set;

public final class UpdateOwnProfile {
    private static final Set<String> ALLOWED = Set.of("fullName", "birthDate", "sex", "phone", "address");
    private final OwnProfileRepository repo; private final PatientTransactions tx; private final OwnProfileAudit audit;
    private final AccountAdministration accounts; private final Clock clock;
    public UpdateOwnProfile(OwnProfileRepository repo, PatientTransactions tx, OwnProfileAudit audit,
                            AccountAdministration accounts, Clock clock) {
        this.repo = repo; this.tx = tx; this.audit = audit; this.accounts = accounts; this.clock = clock;
    }
    public OwnProfileView execute(OwnProfileActor actor, OwnProfilePatch patch) {
        OwnProfileRules.actor(actor);
        if (patch == null || patch.fields().isEmpty() || !ALLOWED.containsAll(patch.fields())) throw new OwnProfileFailure("INVALID_INPUT");
        return tx.required(() -> {
            OwnProfileView old = repo.findByAccountId(actor.id()).orElseThrow(() -> new OwnProfileFailure("PROFILE_NOT_FOUND"));
            String name = patch.fields().contains("fullName") ? OwnProfileRules.name(patch.fullName()) : old.fullName();
            String birth = patch.fields().contains("birthDate") ? OwnProfileRules.birthDate(patch.birthDate(), clock) : old.birthDate();
            String sex = patch.fields().contains("sex") ? OwnProfileRules.sex(patch.sex()) : old.sex();
            String phone = patch.fields().contains("phone") ? OwnProfileRules.optional(patch.phone(), 30) : old.phone();
            String address = patch.fields().contains("address") ? OwnProfileRules.optional(patch.address(), 500) : old.address();
            repo.update(actor.id(), name, birth, sex, phone, address);
            accounts.updateContact(actor.id(), name, phone);
            audit.append(actor.id(), old.patientId());
            return repo.findByAccountId(actor.id()).orElseThrow();
        });
    }
}
