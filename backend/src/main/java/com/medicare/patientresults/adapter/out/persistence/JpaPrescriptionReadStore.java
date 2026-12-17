package com.medicare.patientresults.adapter.out.persistence;

import com.medicare.patientresults.application.model.PatientPrescription;
import com.medicare.patientresults.application.model.PatientPrescriptionPage;
import com.medicare.patientresults.application.port.out.PrescriptionReadRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaPrescriptionReadStore implements PrescriptionReadRepository {
    @PersistenceContext EntityManager em;

    private static final String FROM = " from prescriptions p join encounters e on e.id=p.encounter_id and e.patient_id=p.patient_id " +
            "join patients pt on pt.id=p.patient_id";
    private static final String SELECT = "select p.id,p.code,p.encounter_id,p.status,p.notes,p.created_at" + FROM;

    @Override
    public PatientPrescriptionPage list(long patientUserId, int page, int size) {
        String filter = " where pt.user_id=?1 and e.status='completed'";
        List<?> rows = em.createNativeQuery(SELECT + filter + " order by p.created_at desc,p.id desc")
                .setParameter(1, patientUserId).setFirstResult(page * size).setMaxResults(size).getResultList();
        List<PatientPrescription> items = rows.stream().map(row -> withItems(view((Object[]) row))).toList();
        long total = ((Number) em.createNativeQuery("select count(*)" + FROM + filter)
                .setParameter(1, patientUserId).getSingleResult()).longValue();
        return new PatientPrescriptionPage(items, page, size, total);
    }

    @Override
    public Optional<PatientPrescription> find(long patientUserId, long id) {
        List<?> rows = em.createNativeQuery(SELECT + " where pt.user_id=?1 and p.id=?2 and e.status='completed'")
                .setParameter(1, patientUserId).setParameter(2, id).getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(withItems(view((Object[]) rows.getFirst())));
    }

    private PatientPrescription view(Object[] row) {
        return new PatientPrescription(((Number) row[0]).longValue(), (String) row[1], ((Number) row[2]).longValue(),
                (String) row[3], (String) row[4], ((Number) row[5]).longValue(), List.of());
    }

    private PatientPrescription withItems(PatientPrescription prescription) {
        List<?> rows = em.createNativeQuery("select pi.id,pi.medication_id,m.code,m.name,pi.dose_text,pi.route," +
                        "pi.frequency_text,coalesce(pi.duration_days,0),pi.quantity,pi.instructions from prescription_items pi " +
                        "join medications m on m.id=pi.medication_id where pi.prescription_id=?1 order by pi.id")
                .setParameter(1, prescription.id()).getResultList();
        List<PatientPrescription.Item> items = new ArrayList<>();
        for (Object row : rows) {
            Object[] r = (Object[]) row;
            items.add(new PatientPrescription.Item(((Number) r[0]).longValue(), ((Number) r[1]).longValue(),
                    (String) r[2], (String) r[3], (String) r[4], (String) r[5], (String) r[6],
                    ((Number) r[7]).intValue(), ((Number) r[8]).longValue(), (String) r[9]));
        }
        return new PatientPrescription(prescription.id(), prescription.code(), prescription.encounterId(),
                prescription.status(), prescription.notes(), prescription.createdAt(), items);
    }
}
