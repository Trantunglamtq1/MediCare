package com.medicare.visits.application.port.out;

import com.medicare.visits.application.model.Visit;
import com.medicare.visits.application.model.VisitPage;
import java.util.Optional;

public interface VisitRepository {
    VisitPage list(long patientUserId, long now, long from, long to, String status, int page, int size);
    Optional<Visit> find(long patientUserId, long now, long id);
}
