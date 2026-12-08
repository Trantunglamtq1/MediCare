package com.medicare.followup;

import com.medicare.followup.application.model.FollowUpOrder;
import com.medicare.followup.application.port.out.FollowUpRepository;
import com.medicare.followup.application.usecase.ManageFollowUps;
import com.medicare.followup.domain.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class FollowUpOrderUseCaseTests {
    private static final DoctorActor DOCTOR = new DoctorActor(7, Set.of("doctor"));
    private static final PatientActor PATIENT = new PatientActor(8, Set.of("patient"));

    @Test void rejectsWrongRoleInvalidWindowAndInvalidNote() {
        var use = new ManageFollowUps(new Fake());
        assertThatThrownBy(() -> use.create(new DoctorActor(7, Set.of("patient")), 3, 200, 300, "note", 100))
                .hasMessage("FORBIDDEN");
        assertThatThrownBy(() -> use.create(DOCTOR, 3, 99, 300, "note", 100))
                .hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> use.create(DOCTOR, 3, 200, 300, " ", 100))
                .hasMessage("INVALID_INPUT");
    }

    @Test void validatesAndDelegatesDoctorAndPatientReads() {
        var fake = new Fake();
        var use = new ManageFollowUps(fake);
        use.create(DOCTOR, 3, 200, 300, " review ", 100);
        use.doctorList(DOCTOR, 20, 0);
        use.patientList(PATIENT, 20, 0);
        assertThat(fake.calls).containsExactly("create", "doctor", "patient");
    }

    private static final class Fake implements FollowUpRepository {
        final List<String> calls = new ArrayList<>();
        public FollowUpOrder create(long doctor, FollowUpOrder draft) { calls.add("create"); return draft; }
        public List<FollowUpOrder> listForDoctor(long doctor, int limit, int offset) { calls.add("doctor"); return List.of(); }
        public List<FollowUpOrder> listForPatient(long patient, int limit, int offset) { calls.add("patient"); return List.of(); }
    }
}
