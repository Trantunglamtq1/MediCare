package com.medicare.patientresults.adapter.out.persistence;

import com.medicare.patientresults.application.model.PatientMedicalRecord;
import com.medicare.patientresults.application.model.PatientMedicalRecordPage;
import com.medicare.patientresults.application.port.out.MedicalRecordReadRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaMedicalRecordReadStore implements MedicalRecordReadRepository {
    @PersistenceContext EntityManager em;

    private static final String FROM = " from encounters e join appointments a on a.id=e.appointment_id and a.patient_id=e.patient_id " +
            "join patients p on p.id=e.patient_id join doctor_shifts s on s.id=a.shift_id " +
            "join doctor_clinics dc on dc.id=s.assignment_id join doctors d on d.id=dc.doctor_id";

    private static final String SELECT = "select e.id,e.appointment_id,d.id,e.status,e.chief_complaint,e.examination_notes," +
            "e.treatment_notes,e.diagnosis_notes,e.observations_notes,e.created_at" + FROM;

    @Override
    public PatientMedicalRecordPage list(long patientUserId, int page, int size) {
        String filter = " where p.user_id=?1 and e.status='completed'";
        List<PatientMedicalRecord> items = ((List<?>) em.createNativeQuery(SELECT + filter + " order by e.created_at desc,e.id desc")
                .setParameter(1, patientUserId).setFirstResult(page * size).setMaxResults(size).getResultList())
                .stream().map(row -> view((Object[]) row)).toList();
        long total = ((Number) em.createNativeQuery("select count(*)" + FROM + filter)
                .setParameter(1, patientUserId).getSingleResult()).longValue();
        return new PatientMedicalRecordPage(items, page, size, total);
    }

    @Override
    public Optional<PatientMedicalRecord> find(long patientUserId, long id) {
        List<?> rows = em.createNativeQuery(SELECT + " where p.user_id=?1 and e.id=?2 and e.status='completed'")
                .setParameter(1, patientUserId).setParameter(2, id).getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(view((Object[]) rows.getFirst()));
    }

    private PatientMedicalRecord view(Object[] row) {
        return new PatientMedicalRecord(((Number) row[0]).longValue(), ((Number) row[1]).longValue(),
                ((Number) row[2]).longValue(), (String) row[3], (String) row[4], (String) row[5],
                (String) row[6], (String) row[7], (String) row[8], ((Number) row[9]).longValue());
    }
}
