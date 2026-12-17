package com.medicare.visits.application.usecase;

import com.medicare.visits.application.model.Visit;
import com.medicare.visits.application.model.VisitPage;
import com.medicare.visits.application.port.out.VisitRepository;
import com.medicare.visits.domain.*;

public final class VisitHistory {
    private final VisitRepository repository;

    public VisitHistory(VisitRepository repository) {
        this.repository = repository;
    }

    public VisitPage list(PatientActor actor, int page, int size, Long from, Long to,
                          String status, long now) {
        requirePatient(actor);
        validatePage(page, size);
        long start = from == null ? 0 : from;
        long end = to == null ? Long.MAX_VALUE : to;
        if (start <= 0 && from != null || end <= 0 && to != null || end <= start) {
            throw new VisitFailure("INVALID_INPUT");
        }
        if (status != null && !java.util.Set.of("completed", "no_show").contains(status)) {
            throw new VisitFailure("INVALID_INPUT");
        }
        if (now <= 0) throw new VisitFailure("INVALID_INPUT");
        return repository.list(actor.id(), now, start, end, status, page, size);
    }

    public Visit get(PatientActor actor, long id, long now) {
        requirePatient(actor);
        if (id <= 0 || now <= 0) throw new VisitFailure("INVALID_INPUT");
        return repository.find(actor.id(), now, id).orElseThrow(() -> new VisitFailure("NOT_FOUND"));
    }

    private static void requirePatient(PatientActor actor) {
        if (actor == null || !actor.valid()) throw new VisitFailure("FORBIDDEN");
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || page > 1_000_000 || size < 1 || size > 100) {
            throw new VisitFailure("INVALID_INPUT");
        }
    }
}
