package com.medicare.patientresults.application.port.out;

import com.medicare.patientresults.application.model.PatientMedicalRecord;
import com.medicare.patientresults.application.model.PatientMedicalRecordPage;
import java.util.Optional;

public interface MedicalRecordReadRepository {
    PatientMedicalRecordPage list(long patientUserId, int page, int size);
    Optional<PatientMedicalRecord> find(long patientUserId, long id);
}
