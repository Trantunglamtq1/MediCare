package com.medicare.prescriptions;

import com.medicare.prescriptions.application.model.Prescription;
import com.medicare.prescriptions.application.port.out.PrescriptionRepository;
import com.medicare.prescriptions.application.usecase.ManagePrescriptions;
import com.medicare.prescriptions.domain.DoctorActor;
import com.medicare.prescriptions.domain.PrescriptionFailure;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class PrescriptionUseCaseTests {
    private static final DoctorActor DOCTOR = new DoctorActor(7, Set.of("doctor"));
    private static final Prescription.Item ITEM = new Prescription.Item(0, 4, null, null, "1 tablet", "oral", "daily", 5, 10, "after meal");

    @Test void rejectsNonDoctorEmptyOrInvalidPrescription() {
        var use = new ManagePrescriptions(new Fake());
        assertThatThrownBy(() -> use.medications(new DoctorActor(7, Set.of("patient")), null, 10, 0))
                .isInstanceOf(PrescriptionFailure.class).hasMessage("FORBIDDEN");
        assertThatThrownBy(() -> use.create(DOCTOR, 3, null, List.of(), 1))
                .isInstanceOf(PrescriptionFailure.class).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> use.create(DOCTOR, 3, null,
                List.of(new Prescription.Item(0, 4, null, null, "", null, null, 0, 1, null)), 1))
                .isInstanceOf(PrescriptionFailure.class).hasMessage("INVALID_INPUT");
    }

    @Test void delegatesMedicationLookupAndVersionedLifecycle() {
        var repo = new Fake(); var use = new ManagePrescriptions(repo);
        use.medications(DOCTOR, "amox", 20, 0);
        use.create(DOCTOR, 11, "infection", List.of(ITEM), 10);
        use.update(DOCTOR, 1, 0, "updated", List.of(ITEM), 11);
        use.cancel(DOCTOR, 1, 1, "course stopped", 12);
        assertThat(repo.calls).containsExactly("medications", "create", "update:0", "cancel:1");
    }

    private static final class Fake implements PrescriptionRepository {
        final List<String> calls = new ArrayList<>();
        public List<Medication> medications(String q, int limit, int offset){calls.add("medications");return List.of();}
        public Prescription create(long d,long e,String n,List<Prescription.Item> i,long now){calls.add("create");return null;}
        public Prescription find(long d,long id){calls.add("find");return null;}
        public Prescription update(long d,long id,long v,String n,List<Prescription.Item> i,long now){calls.add("update:"+v);return null;}
        public Prescription cancel(long d,long id,long v,String reason,long now){calls.add("cancel:"+v);return null;}
    }
}
