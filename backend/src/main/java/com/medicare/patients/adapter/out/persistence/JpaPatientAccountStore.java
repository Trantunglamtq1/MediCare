package com.medicare.patients.adapter.out.persistence;

import com.medicare.patients.application.model.PatientAccountPage;
import com.medicare.patients.application.model.PatientAccountView;
import com.medicare.patients.application.port.out.PatientAccountRepository;
import com.medicare.patients.application.port.out.PatientAudit;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaPatientAccountStore implements PatientAccountRepository, PatientAudit {
    private static final String FROM = " from users u left join patients p on p.user_id=u.id ";
    private static final String SCOPE = " exists(select 1 from user_roles ur join roles r on r.id=ur.role_id where ur.user_id=u.id and r.code='patient')"
            + " and not exists(select 1 from user_roles ur join roles r on r.id=ur.role_id where ur.user_id=u.id and r.code<>'patient')";
    private static final String SELECT = "select u.id,u.email,u.full_name,u.phone,u.status,p.id,p.code";

    @PersistenceContext private EntityManager em;
    private final Clock clock;

    public JpaPatientAccountStore(Clock clock) { this.clock = clock; }

    @Override public PatientAccountPage list(int page, int size, String query, String status) {
        String where = " where " + SCOPE + " and (instr(lower(u.full_name),:q)>0 or instr(lower(u.email),:q)>0 or instr(lower(coalesce(p.code,'')),:q)>0)";
        if (status != null) where += " and u.status=:status";
        Query count = em.createNativeQuery("select count(*)" + FROM + where);
        Query rows = em.createNativeQuery(SELECT + FROM + where + " order by u.id");
        for (Query request : List.of(count, rows)) {
            request.setParameter("q", query.toLowerCase(Locale.ROOT));
            if (status != null) request.setParameter("status", status);
        }
        long total = ((Number) count.getSingleResult()).longValue();
        List<?> raw = rows.setFirstResult(page * size).setMaxResults(size).getResultList();
        return new PatientAccountPage(raw.stream().map(row -> view((Object[]) row)).toList(), page, size, total);
    }

    @Override public Optional<PatientAccountView> find(long accountId) {
        List<?> rows = em.createNativeQuery(SELECT + FROM + " where u.id=?1 and " + SCOPE)
                .setParameter(1, accountId).getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(view((Object[]) rows.getFirst()));
    }

    private PatientAccountView view(Object[] row) {
        return new PatientAccountView(((Number) row[0]).longValue(), (String) row[1], (String) row[2],
                (String) row[3], (String) row[4], row[5] == null ? null : ((Number) row[5]).longValue(), (String) row[6]);
    }

    @Override @Transactional public void append(long actor, long accountId) {
        em.createNativeQuery("insert into audit_logs(actor_user_id,action,entity_type,entity_key,summary,created_at) values(?1,'PATIENT_ACCOUNT_STATUS_CHANGED','patient_account',?2,'Patient account status changed',?3)")
                .setParameter(1, actor).setParameter(2, Long.toString(accountId))
                .setParameter(3, clock.instant().getEpochSecond()).executeUpdate();
    }
}
