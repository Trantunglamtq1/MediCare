package com.medicare.visits.adapter.out.persistence;

import com.medicare.visits.application.model.Visit;
import com.medicare.visits.application.model.VisitPage;
import com.medicare.visits.application.port.out.VisitRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaVisitStore implements VisitRepository {
    @PersistenceContext EntityManager em;

    private static final String BASE = " from appointments a join patients p on p.id=a.patient_id " +
            "join doctor_shifts s on s.id=a.shift_id join doctor_clinics dc on dc.id=s.assignment_id " +
            "join clinics c on c.id=dc.clinic_id join doctors d on d.id=dc.doctor_id " +
            "join users u on u.id=d.user_id join encounters e on e.appointment_id=a.id";

    private static String select() {
        return "select a.id,a.code,e.id,d.id,u.full_name,dc.clinic_id,c.name,a.starts_at,a.ends_at,a.status,e.status" + BASE;
    }

    private Visit view(Object[] row) {
        return new Visit(((Number) row[0]).longValue(), (String) row[1], ((Number) row[2]).longValue(),
                ((Number) row[3]).longValue(), (String) row[4], ((Number) row[5]).longValue(),
                (String) row[6], ((Number) row[7]).longValue(), ((Number) row[8]).longValue(),
                (String) row[9], (String) row[10]);
    }

    @Override
    public VisitPage list(long patientUserId, long now, long from, long to, String status, int page, int size) {
        String filter = " where p.user_id=?1 and a.ends_at<=?2 and a.starts_at>=?3 and a.ends_at<=?4 " +
                "and a.status in ('completed','no_show')" + (status == null ? "" : " and a.status=?5");
        var query = em.createNativeQuery(select() + filter + " order by a.starts_at desc,a.id desc")
                .setParameter(1, patientUserId).setParameter(2, now).setParameter(3, from).setParameter(4, to)
                .setFirstResult(page * size).setMaxResults(size);
        if (status != null) query.setParameter(5, status);
        List<Visit> items = ((List<?>) query.getResultList()).stream().map(row -> view((Object[]) row)).toList();
        var count = em.createNativeQuery("select count(*)" + BASE + filter)
                .setParameter(1, patientUserId).setParameter(2, now).setParameter(3, from).setParameter(4, to);
        if (status != null) count.setParameter(5, status);
        long total = ((Number) count.getSingleResult()).longValue();
        return new VisitPage(items, page, size, total);
    }

    @Override
    public Optional<Visit> find(long patientUserId, long now, long id) {
        List<?> rows = em.createNativeQuery(select() +
                        " where p.user_id=?1 and a.id=?2 and a.ends_at<=?3 and a.status in ('completed','no_show')")
                .setParameter(1, patientUserId).setParameter(2, id).setParameter(3, now).getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(view((Object[]) rows.getFirst()));
    }
}
