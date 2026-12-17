package com.medicare.patientresults.adapter.in.web;

import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.patientresults.application.model.*;
import com.medicare.patientresults.application.usecase.PatientMedicalRecords;
import com.medicare.patientresults.application.usecase.PatientPrescriptions;
import com.medicare.patientresults.domain.PatientActor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/me")
public class PatientMedicalResultsController {
    private final PatientMedicalRecords records;
    private final PatientPrescriptions prescriptions;

    public PatientMedicalResultsController(PatientMedicalRecords records, PatientPrescriptions prescriptions) {
        this.records = records;
        this.prescriptions = prescriptions;
    }

    public record MedicalRecordView(long id, long appointmentId, long doctorId, String status,
                                    String chiefComplaint, String examinationNotes, String treatmentNotes,
                                    String diagnosisNotes, String observationsNotes, long createdAt) {
        static MedicalRecordView of(PatientMedicalRecord x) {
            return new MedicalRecordView(x.id(), x.appointmentId(), x.doctorId(), x.status(), x.chiefComplaint(),
                    x.examinationNotes(), x.treatmentNotes(), x.diagnosisNotes(), x.observationsNotes(), x.createdAt());
        }
    }

    public record MedicalRecordPageView(List<MedicalRecordView> items, int page, int size, long total) {
        static MedicalRecordPageView of(PatientMedicalRecordPage x) {
            return new MedicalRecordPageView(x.items().stream().map(MedicalRecordView::of).toList(), x.page(), x.size(), x.total());
        }
    }

    public record PrescriptionItemView(long id, long medicationId, String medicationCode, String medicationName,
                                       String doseText, String route, String frequencyText, int durationDays,
                                       long quantity, String instructions) {
        static PrescriptionItemView of(PatientPrescription.Item x) {
            return new PrescriptionItemView(x.id(), x.medicationId(), x.medicationCode(), x.medicationName(),
                    x.doseText(), x.route(), x.frequencyText(), x.durationDays(), x.quantity(), x.instructions());
        }
    }

    public record PrescriptionView(long id, String code, long encounterId, String status, String notes,
                                   long createdAt, List<PrescriptionItemView> items) {
        static PrescriptionView of(PatientPrescription x) {
            return new PrescriptionView(x.id(), x.code(), x.encounterId(), x.status(), x.notes(), x.createdAt(),
                    x.items().stream().map(PrescriptionItemView::of).toList());
        }
    }

    public record PrescriptionPageView(List<PrescriptionView> items, int page, int size, long total) {
        static PrescriptionPageView of(PatientPrescriptionPage x) {
            return new PrescriptionPageView(x.items().stream().map(PrescriptionView::of).toList(), x.page(), x.size(), x.total());
        }
    }

    @GetMapping("/medical-records")
    public MedicalRecordPageView medicalRecords(@AuthenticationPrincipal SessionIdentity identity,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return MedicalRecordPageView.of(records.list(actor(identity), page, size));
    }

    @GetMapping("/medical-records/{id}")
    public MedicalRecordView medicalRecord(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        return MedicalRecordView.of(records.get(actor(identity), id));
    }

    @GetMapping("/prescriptions")
    public PrescriptionPageView prescriptions(@AuthenticationPrincipal SessionIdentity identity,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return PrescriptionPageView.of(prescriptions.list(actor(identity), page, size));
    }

    @GetMapping("/prescriptions/{id}")
    public PrescriptionView prescription(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        return PrescriptionView.of(prescriptions.get(actor(identity), id));
    }

    private PatientActor actor(SessionIdentity identity) {
        return identity == null ? null : new PatientActor(identity.id(), identity.roles());
    }
}
