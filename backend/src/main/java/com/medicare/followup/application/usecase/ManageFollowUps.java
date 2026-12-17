package com.medicare.followup.application.usecase;

import com.medicare.followup.application.model.FollowUpOrder;
import com.medicare.followup.application.port.out.FollowUpRepository;
import com.medicare.followup.domain.*;
import java.util.List;

public final class ManageFollowUps {
    private final FollowUpRepository repository;

    public ManageFollowUps(FollowUpRepository repository) {
        this.repository = repository;
    }

    public FollowUpOrder create(DoctorActor actor, long encounterId, long startsAt, long endsAt,
                                String notes, long now) {
        requireDoctor(actor);
        return repository.create(actor.id(), FollowUpOrder.draft(encounterId, startsAt, endsAt, notes, now));
    }

    public List<FollowUpOrder> doctorList(DoctorActor actor, int limit, int offset) {
        requireDoctor(actor);
        page(limit, offset);
        return repository.listForDoctor(actor.id(), limit, offset);
    }

    public List<FollowUpOrder> patientList(PatientActor actor, int limit, int offset) {
        requirePatient(actor);
        page(limit, offset);
        return repository.listForPatient(actor.id(), limit, offset);
    }

    private static void requireDoctor(DoctorActor actor) {
        if (actor == null || !actor.valid()) throw new FollowUpFailure("FORBIDDEN");
    }

    private static void requirePatient(PatientActor actor) {
        if (actor == null || !actor.valid()) throw new FollowUpFailure("FORBIDDEN");
    }

    private static void page(int limit, int offset) {
        if (limit < 1 || limit > 100 || offset < 0) throw new FollowUpFailure("INVALID_INPUT");
    }
}
