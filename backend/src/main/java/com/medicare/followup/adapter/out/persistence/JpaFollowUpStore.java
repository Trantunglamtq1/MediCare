package com.medicare.followup.adapter.out.persistence;

import com.medicare.followup.application.model.FollowUpOrder;
import com.medicare.followup.application.port.out.FollowUpRepository;
import com.medicare.followup.domain.FollowUpFailure;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
@Transactional(readOnly = true)
public class JpaFollowUpStore implements FollowUpRepository {
    @PersistenceContext EntityManager em;

    private static final String SELECT = "select f.id,f.code,f.encounter_id,f.patient_id,f.doctor_id," +
            "f.starts_at,f.ends_at,f.notes,f.created_at from follow_up_orders f";

    private FollowUpOrder view(Object[] row) {
        return new FollowUpOrder(((Number) row[0]).longValue(), (String) row[1],
                ((Number) row[2]).longValue(), ((Number) row[3]).longValue(),
                ((Number) row[4]).longValue(), ((Number) row[5]).longValue(),
                ((Number) row[6]).longValue(), (String) row[7], ((Number) row[8]).longValue());
    }

    @Override
    @Transactional
    public FollowUpOrder create(long doctorUserId, FollowUpOrder draft) {
        Object[] ownership = authorized(doctorUserId, draft.encounterId());
        try {
            em.createNativeQuery("insert into follow_up_orders(code,encounter_id,patient_id,doctor_id,starts_at,ends_at,notes,created_at) " +
                            "values(?1,?2,?3,?4,?5,?6,?7,?8)")
                    .setParameter(1, "FU-" + java.util.UUID.randomUUID())
                    .setParameter(2, draft.encounterId()).setParameter(3, ((Number) ownership[0]).longValue())
                    .setParameter(4, ((Number) ownership[1]).longValue()).setParameter(5, draft.startsAt())
                    .setParameter(6, draft.endsAt()).setParameter(7, draft.notes()).setParameter(8, draft.createdAt())
                    .executeUpdate();
            long id = ((Number) em.createNativeQuery("select last_insert_rowid()").getSingleResult()).longValue();
            em.createNativeQuery("insert into audit_logs(actor_user_id,action,entity_type,entity_key,summary,created_at) " +
                            "values(?1,'follow_up.created','follow_up_order',?2,'Doctor created follow-up order',?3)")
                    .setParameter(1, doctorUserId).setParameter(2, Long.toString(id)).setParameter(3, draft.createdAt())
                    .executeUpdate();
            em.flush();
            return findForDoctor(doctorUserId, id);
        } catch (PersistenceException e) {
            throw new FollowUpFailure("CONFLICT");
        }
    }

    @Override
    public List<FollowUpOrder> listForDoctor(long doctorUserId, int limit, int offset) {
        return list(SELECT + " join doctors d on d.id=f.doctor_id where d.user_id=?1 order by f.starts_at,f.id limit ?2 offset ?3",
                doctorUserId, limit, offset);
    }

    @Override
    public List<FollowUpOrder> listForPatient(long patientUserId, int limit, int offset) {
        return list(SELECT + " join patients p on p.id=f.patient_id where p.user_id=?1 order by f.starts_at,f.id limit ?2 offset ?3",
                patientUserId, limit, offset);
    }

    private List<FollowUpOrder> list(String sql, long actor, int limit, int offset) {
        return ((List<?>) em.createNativeQuery(sql).setParameter(1, actor).setParameter(2, limit).setParameter(3, offset)
                .getResultList()).stream().map(row -> view((Object[]) row)).toList();
    }

    private FollowUpOrder findForDoctor(long doctorUserId, long id) {
        List<?> rows = em.createNativeQuery(SELECT + " join doctors d on d.id=f.doctor_id where d.user_id=?1 and f.id=?2")
                .setParameter(1, doctorUserId).setParameter(2, id).getResultList();
        if (rows.isEmpty()) throw new FollowUpFailure("NOT_FOUND");
        return view((Object[]) rows.getFirst());
    }

    private Object[] authorized(long doctorUserId, long encounterId) {
        List<?> rows = em.createNativeQuery("select e.patient_id,d.id from encounters e " +
                        "join appointments a on a.id=e.appointment_id join doctor_shifts s on s.id=a.shift_id " +
                        "join doctor_clinics dc on dc.id=s.assignment_id join doctors d on d.id=dc.doctor_id " +
                        "where d.user_id=?1 and e.id=?2")
                .setParameter(1, doctorUserId).setParameter(2, encounterId).getResultList();
        if (rows.isEmpty()) throw new FollowUpFailure("NOT_FOUND");
        return (Object[]) rows.getFirst();
    }
}
