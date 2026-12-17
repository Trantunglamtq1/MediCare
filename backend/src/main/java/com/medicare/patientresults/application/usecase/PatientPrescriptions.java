package com.medicare.patientresults.application.usecase;

import com.medicare.patientresults.application.model.PatientPrescription;
import com.medicare.patientresults.application.model.PatientPrescriptionPage;
import com.medicare.patientresults.application.port.out.PrescriptionReadRepository;
import com.medicare.patientresults.domain.PatientActor;
import com.medicare.patientresults.domain.PatientResultsFailure;

public final class PatientPrescriptions {
    private final PrescriptionReadRepository repository;

    public PatientPrescriptions(PrescriptionReadRepository repository) {
        this.repository = repository;
    }

    public PatientPrescriptionPage list(PatientActor actor, int page, int size) {
        requirePatient(actor);
        validatePage(page, size);
        return repository.list(actor.id(), page, size);
    }

    public PatientPrescription get(PatientActor actor, long id) {
        requirePatient(actor);
        if (id <= 0) throw new PatientResultsFailure("INVALID_INPUT");
        return repository.find(actor.id(), id)
                .orElseThrow(() -> new PatientResultsFailure("NOT_FOUND"));
    }

    private static void requirePatient(PatientActor actor) {
        if (actor == null || !actor.valid()) throw new PatientResultsFailure("FORBIDDEN");
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || page > 1_000_000 || size < 1 || size > 100) {
            throw new PatientResultsFailure("INVALID_INPUT");
        }
    }
}
