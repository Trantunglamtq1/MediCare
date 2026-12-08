package com.medicare.records;

import com.medicare.records.application.model.MedicalRecord;
import com.medicare.records.application.port.out.MedicalRecordRepository;
import com.medicare.records.application.usecase.ManageMedicalRecords;
import com.medicare.records.domain.DoctorActor;
import com.medicare.records.domain.RecordFailure;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class MedicalRecordUseCaseTests {
    private static final DoctorActor DOCTOR = new DoctorActor(7, Set.of("doctor"));
    @Test void rejectsNonDoctorAndOversizedSensitiveText() {
        var use = new ManageMedicalRecords(new Fake());
        assertThatThrownBy(() -> use.history(new DoctorActor(7, Set.of("patient")), 3))
                .isInstanceOf(RecordFailure.class).hasMessage("FORBIDDEN");
        assertThatThrownBy(() -> use.create(DOCTOR, 3, "x".repeat(10001), null, null, null, null, 1))
                .isInstanceOf(RecordFailure.class).hasMessage("INVALID_INPUT");
    }
    @Test void delegatesDraftUpdateAndCompletionWithOptimisticVersion() {
        var repo = new Fake(); var use = new ManageMedicalRecords(repo);
        use.create(DOCTOR, 11, "pain", "normal", "rest", "cold", "bp normal", 10);
        use.update(DOCTOR, 1, 0, "pain", "finding", "medicine", "cold", "bp normal", 11);
        use.complete(DOCTOR, 1, 1, 12);
        assertThat(repo.calls).containsExactly("create", "update:0", "complete:1");
    }
    private static final class Fake implements MedicalRecordRepository {
        final List<String> calls = new ArrayList<>();
        public List<MedicalRecord> history(long d,long p){return List.of();}
        public Optional<MedicalRecord> find(long d,long a){return Optional.empty();}
        public MedicalRecord create(long d,long a,String c,String e,String t,String diagnosis,String observations,long n){calls.add("create");return null;}
        public MedicalRecord update(long d,long i,long v,String c,String e,String t,String diagnosis,String observations,long n){calls.add("update:"+v);return null;}
        public MedicalRecord complete(long d,long i,long v,long n){calls.add("complete:"+v);return null;}
    }
}
