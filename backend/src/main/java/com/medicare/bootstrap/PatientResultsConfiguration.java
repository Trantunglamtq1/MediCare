package com.medicare.bootstrap;

import com.medicare.patientresults.application.port.out.MedicalRecordReadRepository;
import com.medicare.patientresults.application.port.out.PrescriptionReadRepository;
import com.medicare.patientresults.application.usecase.PatientMedicalRecords;
import com.medicare.patientresults.application.usecase.PatientPrescriptions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class PatientResultsConfiguration {
    @Bean PatientMedicalRecords patientMedicalRecords(MedicalRecordReadRepository repository) {
        return new PatientMedicalRecords(repository);
    }

    @Bean PatientPrescriptions patientPrescriptions(PrescriptionReadRepository repository) {
        return new PatientPrescriptions(repository);
    }
}
