package com.medicare.visits;

import com.medicare.visits.application.model.*;
import com.medicare.visits.application.port.out.VisitRepository;
import com.medicare.visits.application.usecase.VisitHistory;
import com.medicare.visits.domain.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class VisitHistoryUseCaseTests {
    private static final PatientActor PATIENT = new PatientActor(7, Set.of("patient"));

    @Test void rejectsWrongRoleInvalidPageAndStatus() {
        var use = new VisitHistory(new Fake());
        assertThatThrownBy(() -> use.list(new PatientActor(7, Set.of("doctor")), 0, 20, null, null, null, 100))
                .hasMessage("FORBIDDEN");
        assertThatThrownBy(() -> use.list(PATIENT, 0, 101, null, null, null, 100))
                .hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> use.list(PATIENT, 0, 20, 200L, 100L, null, 100))
                .hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> use.list(PATIENT, 0, 20, null, null, "booked", 100))
                .hasMessage("INVALID_INPUT");
    }

    @Test void delegatesOwnedListAndDetailReads() {
        var fake = new Fake();
        var use = new VisitHistory(fake);
        use.list(PATIENT, 1, 10, null, null, "completed", 100);
        use.get(PATIENT, 4, 100);
        assertThat(fake.calls).containsExactly("list:1:10:completed", "get:4");
    }

    private static final class Fake implements VisitRepository {
        final List<String> calls = new ArrayList<>();
        public VisitPage list(long user, long now, long from, long to, String status, int page, int size) {
            calls.add("list:" + page + ":" + size + ":" + status);
            return new VisitPage(List.of(), page, size, 0);
        }
        public Optional<Visit> find(long user, long now, long id) {
            calls.add("get:" + id);
            return Optional.of(new Visit(id, "A", 1, 2, "Doctor", 3, "Clinic", 10, 20, "completed", "completed"));
        }
    }
}
