package com.medicare.patients.adapter.out.persistence;

import com.medicare.patients.application.model.OwnProfileView;
import com.medicare.patients.application.port.out.OwnProfileRepository;
import com.medicare.patients.application.port.out.OwnProfileAudit;
import com.medicare.patients.domain.OwnProfileFailure;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

@Repository @Transactional(readOnly = true)
public class JpaOwnProfileStore implements OwnProfileRepository, OwnProfileAudit {
    @PersistenceContext private EntityManager em;
    private final Clock clock;
    public JpaOwnProfileStore(Clock clock) { this.clock = clock; }
    @Override public Optional<OwnProfileView> findByAccountId(long accountId) {
        List<?> rows = em.createNativeQuery("select u.id,p.id,p.code,u.email,p.full_name,p.birth_date,p.sex,p.phone,p.address"
                + " from patients p join users u on u.id=p.user_id where u.id=?1")
                .setParameter(1, accountId).getResultList();
        if (rows.isEmpty()) return Optional.empty();
        Object[] row = (Object[]) rows.getFirst();
        return Optional.of(new OwnProfileView(((Number) row[0]).longValue(), ((Number) row[1]).longValue(),
                (String) row[2], (String) row[3], (String) row[4], (String) row[5],
                (String) row[6], (String) row[7], (String) row[8]));
    }
    @Override @Transactional public void update(long accountId, String name, String birthDate, String sex,
                                                 String phone, String address) {
        int changed = em.createNativeQuery("update patients set full_name=?1,birth_date=?2,sex=?3,phone=?4,address=?5 where user_id=?6")
                .setParameter(1, name).setParameter(2, birthDate).setParameter(3, sex)
                .setParameter(4, phone).setParameter(5, address).setParameter(6, accountId).executeUpdate();
        if (changed != 1) throw new OwnProfileFailure("PROFILE_NOT_FOUND");
    }
    @Override @Transactional public void append(long actorId, long patientId) {
        em.createNativeQuery("insert into audit_logs(actor_user_id,action,entity_type,entity_key,summary,created_at) values(?1,'PATIENT_PROFILE_UPDATED','patient_profile',?2,'Own profile updated',?3)")
                .setParameter(1, actorId).setParameter(2, Long.toString(patientId))
                .setParameter(3, clock.instant().getEpochSecond()).executeUpdate();
    }
}
