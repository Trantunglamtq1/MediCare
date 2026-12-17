package com.medicare.patientresults;

import com.medicare.patientresults.application.model.*;
import com.medicare.patientresults.application.port.out.*;
import com.medicare.patientresults.application.usecase.PatientMedicalRecords;
import com.medicare.patientresults.application.usecase.PatientPrescriptions;
import com.medicare.patientresults.domain.PatientActor;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class PatientMedicalResultsUseCaseTests {
    private static final PatientActor PATIENT = new PatientActor(7, Set.of("patient"));

    @Test void rejectsWrongRoleInvalidPagingAndIdentifiers() {
        var records = new PatientMedicalRecords(new RecordFake());
        var prescriptions = new PatientPrescriptions(new PrescriptionFake());
        assertThatThrownBy(() -> records.list(new PatientActor(7, Set.of("doctor")), 0, 20))
                .hasMessage("FORBIDDEN");
        assertThatThrownBy(() -> records.list(PATIENT, 0, 101)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> prescriptions.list(PATIENT, -1, 20)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> prescriptions.get(PATIENT, 0)).hasMessage("INVALID_INPUT");
    }

    @Test void delegatesPatientRecordAndPrescriptionReads() {
        var recordRepo = new RecordFake();
        var prescriptionRepo = new PrescriptionFake();
        var records = new PatientMedicalRecords(recordRepo);
        var prescriptions = new PatientPrescriptions(prescriptionRepo);
        records.list(PATIENT, 1, 10);
        records.get(PATIENT, 4);
        prescriptions.list(PATIENT, 2, 5);
        prescriptions.get(PATIENT, 8);
        assertThat(recordRepo.calls).containsExactly("list:1:10", "get:4");
        assertThat(prescriptionRepo.calls).containsExactly("list:2:5", "get:8");
    }

    private static final class RecordFake implements MedicalRecordReadRepository {
        final List<String> calls = new ArrayList<>();
        public PatientMedicalRecordPage list(long user, int page, int size) { calls.add("list:" + page + ":" + size); return new PatientMedicalRecordPage(List.of(), page, size, 0); }
        public Optional<PatientMedicalRecord> find(long user, long id) { calls.add("get:" + id); return Optional.of(new PatientMedicalRecord(id, 1, 2, "completed", "c", "e", "t", "d", "o", 10)); }
    }

    private static final class PrescriptionFake implements PrescriptionReadRepository {
        final List<String> calls = new ArrayList<>();
        public PatientPrescriptionPage list(long user, int page, int size) { calls.add("list:" + page + ":" + size); return new PatientPrescriptionPage(List.of(), page, size, 0); }
        public Optional<PatientPrescription> find(long user, long id) { calls.add("get:" + id); return Optional.of(new PatientPrescription(id, "RX", 2, "active", "n", 10, List.of())); }
    }
}
