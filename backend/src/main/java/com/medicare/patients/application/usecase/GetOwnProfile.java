package com.medicare.patients.application.usecase;
import com.medicare.patients.application.model.OwnProfileView;
import com.medicare.patients.application.port.out.*;
import com.medicare.patients.domain.*;
public final class GetOwnProfile {
    private final OwnProfileRepository repo; private final PatientTransactions tx;
    public GetOwnProfile(OwnProfileRepository repo, PatientTransactions tx) { this.repo = repo; this.tx = tx; }
    public OwnProfileView execute(OwnProfileActor actor) {
        OwnProfileRules.actor(actor);
        return tx.required(() -> repo.findByAccountId(actor.id()).orElseThrow(() -> new OwnProfileFailure("PROFILE_NOT_FOUND")));
    }
}
