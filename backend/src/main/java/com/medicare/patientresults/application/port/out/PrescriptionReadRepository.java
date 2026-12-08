package com.medicare.patientresults.application.port.out;

import com.medicare.patientresults.application.model.PatientPrescription;
import com.medicare.patientresults.application.model.PatientPrescriptionPage;
import java.util.Optional;

public interface PrescriptionReadRepository {
    PatientPrescriptionPage list(long patientUserId, int page, int size);
    Optional<PatientPrescription> find(long patientUserId, long id);
}
