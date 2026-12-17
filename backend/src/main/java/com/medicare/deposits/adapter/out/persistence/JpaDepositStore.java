package com.medicare.deposits.adapter.out.persistence;

import com.medicare.deposits.application.model.DepositPage;
import com.medicare.deposits.application.port.out.DepositRepository;
import com.medicare.deposits.application.port.out.DepositSettingsRepository;
import com.medicare.deposits.domain.DepositFailure;
import com.medicare.deposits.domain.DepositOrder;
import com.medicare.deposits.domain.DepositSettings;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaDepositStore implements DepositRepository, DepositSettingsRepository {
    @PersistenceContext
    EntityManager em;

    private static final String SELECT = """
            SELECT d.id, d.code, d.appointment_id, a.code, d.patient_id, p.full_name,
                   d.amount_minor, d.currency, d.status, d.provider,
                   d.bank_bin, d.bank_name, d.account_number, d.account_holder,
                   d.transfer_content, d.qr_payload, d.request_key, d.provider_reference, d.refund_reason,
                   d.version, d.expires_at, d.paid_at, d.refunded_at, d.created_at, d.updated_at
            FROM appointment_deposits d
            JOIN appointments a ON a.id = d.appointment_id
            JOIN patients p ON p.id = d.patient_id
            """;

    @Override
    public DepositSettings get() {
        List<?> rows = em.createNativeQuery("""
                SELECT default_amount_minor, currency, expiry_minutes, bank_bin, bank_name, account_number, account_holder, updated_at
                FROM deposit_settings WHERE id = 1
                """).getResultList();
        if (rows.isEmpty()) {
            return new DepositSettings(100_000L, "VND", 15, "970436", "Vietcombank", "1029384756", "PHONG KHAM MEDICARE", 0L);
        }
        Object[] r = (Object[]) rows.getFirst();
        return new DepositSettings(
                ((Number) r[0]).longValue(),
                (String) r[1],
                ((Number) r[2]).intValue(),
                (String) r[3],
                (String) r[4],
                (String) r[5],
                (String) r[6],
                ((Number) r[7]).longValue()
        );
    }

    @Override
    @Transactional
    public DepositSettings save(DepositSettings s, long actorUserId) {
        em.createNativeQuery("""
                INSERT INTO deposit_settings(id, default_amount_minor, currency, expiry_minutes, bank_bin, bank_name, account_number, account_holder, updated_at)
                VALUES(1, ?1, 'VND', ?2, ?3, ?4, ?5, ?6, ?7)
                ON CONFLICT(id) DO UPDATE SET
                    default_amount_minor = excluded.default_amount_minor,
                    expiry_minutes = excluded.expiry_minutes,
                    bank_bin = excluded.bank_bin,
                    bank_name = excluded.bank_name,
                    account_number = excluded.account_number,
                    account_holder = excluded.account_holder,
                    updated_at = excluded.updated_at
                """)
                .setParameter(1, s.defaultAmountMinor())
                .setParameter(2, s.expiryMinutes())
                .setParameter(3, s.bankBin())
                .setParameter(4, s.bankName())
                .setParameter(5, s.accountNumber())
                .setParameter(6, s.accountHolder())
                .setParameter(7, s.updatedAt())
                .executeUpdate();
        audit(actorUserId, "deposit_settings.updated", "deposit_settings", "1", "Admin updated deposit QR settings", s.updatedAt());
        em.flush();
        return get();
    }

    @Override
    @Transactional
    public void expireOverdue(long nowEpochSeconds) {
        List<?> expiredIds = em.createNativeQuery("""
                SELECT id FROM appointment_deposits
                WHERE status = 'pending' AND expires_at <= ?1
                """).setParameter(1, nowEpochSeconds).getResultList();
        if (expiredIds.isEmpty()) return;
        em.createNativeQuery("""
                UPDATE appointment_deposits
                SET status = 'expired', version = version + 1, updated_at = ?1
                WHERE status = 'pending' AND expires_at <= ?1
                """).setParameter(1, nowEpochSeconds).executeUpdate();
        for (Object obj : expiredIds) {
            long id = ((Number) obj).longValue();
            insertEvent(id, "expired", null, "Deposit QR expired automatically", nowEpochSeconds);
        }
        em.flush();
    }

    @Override
    public Optional<OwnedAppointment> findOwnedAppointment(long userId, long appointmentId) {
        List<?> rows = em.createNativeQuery("""
                SELECT a.id, a.code, p.id, p.full_name, a.status
                FROM appointments a
                JOIN patients p ON p.id = a.patient_id
                WHERE p.user_id = ?1 AND a.id = ?2
                """).setParameter(1, userId).setParameter(2, appointmentId).getResultList();
        if (rows.isEmpty()) return Optional.empty();
        Object[] r = (Object[]) rows.getFirst();
        return Optional.of(new OwnedAppointment(
                ((Number) r[0]).longValue(),
                (String) r[1],
                ((Number) r[2]).longValue(),
                (String) r[3],
                (String) r[4]
        ));
    }

    @Override
    public Optional<DepositOrder> findByPatientAndRequestKey(long patientId, String requestKey) {
        List<?> rows = em.createNativeQuery(SELECT + " WHERE d.patient_id = ?1 AND d.request_key = ?2")
                .setParameter(1, patientId)
                .setParameter(2, requestKey)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(map((Object[]) rows.getFirst()));
    }

    @Override
    public Optional<DepositOrder> findActivePendingOrPaidForAppointment(long appointmentId) {
        List<?> rows = em.createNativeQuery(SELECT + " WHERE d.appointment_id = ?1 AND d.status IN ('pending','paid') ORDER BY d.id DESC LIMIT 1")
                .setParameter(1, appointmentId)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(map((Object[]) rows.getFirst()));
    }

    @Override
    @Transactional
    public DepositOrder create(DepositOrder draft, long actorUserId) {
        em.createNativeQuery("""
                INSERT INTO appointment_deposits(
                    code, appointment_id, patient_id, amount_minor, currency, status, provider,
                    bank_bin, bank_name, account_number, account_holder, transfer_content, qr_payload,
                    request_key, version, expires_at, created_at, updated_at
                ) VALUES(?1,?2,?3,?4,?5,?6,?7,?8,?9,?10,?11,?12,?13,?14,0,?15,?16,?17)
                """)
                .setParameter(1, draft.code())
                .setParameter(2, draft.appointmentId())
                .setParameter(3, draft.patientId())
                .setParameter(4, draft.amountMinor())
                .setParameter(5, draft.currency())
                .setParameter(6, draft.status())
                .setParameter(7, draft.provider())
                .setParameter(8, draft.bankBin())
                .setParameter(9, draft.bankName())
                .setParameter(10, draft.accountNumber())
                .setParameter(11, draft.accountHolder())
                .setParameter(12, draft.transferContent())
                .setParameter(13, draft.qrPayload())
                .setParameter(14, draft.requestKey())
                .setParameter(15, draft.expiresAt())
                .setParameter(16, draft.createdAt())
                .setParameter(17, draft.updatedAt())
                .executeUpdate();
        long id = ((Number) em.createNativeQuery("SELECT last_insert_rowid()").getSingleResult()).longValue();
        insertEvent(id, "created", actorUserId, "VietQR deposit created for appointment " + draft.appointmentCode(), draft.createdAt());
        audit(actorUserId, "deposit.created", "appointment_deposit", Long.toString(id), "Created QR deposit " + draft.code(), draft.createdAt());
        em.flush();
        return findById(id).orElseThrow();
    }

    @Override
    public Optional<DepositOrder> findOwned(long userId, long depositId) {
        List<?> rows = em.createNativeQuery(SELECT + " WHERE p.user_id = ?1 AND d.id = ?2")
                .setParameter(1, userId)
                .setParameter(2, depositId)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(map((Object[]) rows.getFirst()));
    }

    @Override
    public Optional<DepositOrder> findById(long depositId) {
        List<?> rows = em.createNativeQuery(SELECT + " WHERE d.id = ?1")
                .setParameter(1, depositId)
                .getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(map((Object[]) rows.getFirst()));
    }

    @Override
    public DepositPage listOwned(long userId, String status, int page, int size) {
        String where = " WHERE p.user_id = ?1" + (status == null ? "" : " AND d.status = ?2");
        var q = em.createNativeQuery(SELECT + where + " ORDER BY d.created_at DESC, d.id DESC")
                .setParameter(1, userId)
                .setFirstResult(page * size)
                .setMaxResults(size);
        var countQ = em.createNativeQuery("SELECT COUNT(*) FROM appointment_deposits d JOIN patients p ON p.id = d.patient_id" + where)
                .setParameter(1, userId);
        if (status != null) {
            q.setParameter(2, status);
            countQ.setParameter(2, status);
        }
        List<DepositOrder> items = ((List<?>) q.getResultList()).stream().map(x -> map((Object[]) x)).toList();
        long total = ((Number) countQ.getSingleResult()).longValue();
        return new DepositPage(items, page, size, total);
    }

    @Override
    public DepositPage listAll(String status, String query, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        if (status != null) where.append(" AND d.status = :status");
        if (query != null && !query.isBlank()) {
            where.append(" AND (lower(d.code) LIKE :q OR lower(d.transfer_content) LIKE :q OR lower(a.code) LIKE :q OR lower(p.full_name) LIKE :q)");
        }
        var q = em.createNativeQuery(SELECT + where + " ORDER BY d.created_at DESC, d.id DESC")
                .setFirstResult(page * size)
                .setMaxResults(size);
        var countQ = em.createNativeQuery("SELECT COUNT(*) FROM appointment_deposits d JOIN appointments a ON a.id = d.appointment_id JOIN patients p ON p.id = d.patient_id" + where);
        if (status != null) {
            q.setParameter("status", status);
            countQ.setParameter("status", status);
        }
        if (query != null && !query.isBlank()) {
            String like = "%" + query.toLowerCase() + "%";
            q.setParameter("q", like);
            countQ.setParameter("q", like);
        }
        List<DepositOrder> items = ((List<?>) q.getResultList()).stream().map(x -> map((Object[]) x)).toList();
        long total = ((Number) countQ.getSingleResult()).longValue();
        return new DepositPage(items, page, size, total);
    }

    @Override
    @Transactional
    public DepositOrder markPaid(long depositId, long expectedVersion, String providerReference, String eventType, long actorUserId, long nowEpochSeconds) {
        int updated = em.createNativeQuery("""
                UPDATE appointment_deposits
                SET status = 'paid', provider_reference = ?1, paid_at = ?2, updated_at = ?2, version = version + 1
                WHERE id = ?3 AND version = ?4 AND status = 'pending' AND expires_at > ?2
                """)
                .setParameter(1, providerReference)
                .setParameter(2, nowEpochSeconds)
                .setParameter(3, depositId)
                .setParameter(4, expectedVersion)
                .executeUpdate();
        if (updated != 1) throw new DepositFailure("CONFLICT");
        insertEvent(depositId, eventType, actorUserId, "Payment confirmed: " + providerReference, nowEpochSeconds);
        audit(actorUserId, "deposit.paid", "appointment_deposit", Long.toString(depositId), "Deposit paid (" + eventType + ")", nowEpochSeconds);
        em.flush();
        return findById(depositId).orElseThrow();
    }

    @Override
    @Transactional
    public DepositOrder markCancelled(long depositId, long expectedVersion, long actorUserId, long nowEpochSeconds) {
        int updated = em.createNativeQuery("""
                UPDATE appointment_deposits
                SET status = 'cancelled', updated_at = ?1, version = version + 1
                WHERE id = ?2 AND version = ?3 AND status = 'pending'
                """)
                .setParameter(1, nowEpochSeconds)
                .setParameter(2, depositId)
                .setParameter(3, expectedVersion)
                .executeUpdate();
        if (updated != 1) throw new DepositFailure("CONFLICT");
        insertEvent(depositId, "cancelled", actorUserId, "Deposit cancelled by patient", nowEpochSeconds);
        audit(actorUserId, "deposit.cancelled", "appointment_deposit", Long.toString(depositId), "Deposit cancelled", nowEpochSeconds);
        em.flush();
        return findById(depositId).orElseThrow();
    }

    @Override
    @Transactional
    public DepositOrder markRefunded(long depositId, long expectedVersion, String reason, long actorUserId, long nowEpochSeconds) {
        int updated = em.createNativeQuery("""
                UPDATE appointment_deposits
                SET status = 'refunded', refund_reason = ?1, refunded_at = ?2, updated_at = ?2, version = version + 1
                WHERE id = ?3 AND version = ?4 AND status = 'paid'
                """)
                .setParameter(1, reason)
                .setParameter(2, nowEpochSeconds)
                .setParameter(3, depositId)
                .setParameter(4, expectedVersion)
                .executeUpdate();
        if (updated != 1) throw new DepositFailure("CONFLICT");
        insertEvent(depositId, "refunded", actorUserId, reason, nowEpochSeconds);
        audit(actorUserId, "deposit.refunded", "appointment_deposit", Long.toString(depositId), "Deposit refunded: " + reason, nowEpochSeconds);
        em.flush();
        return findById(depositId).orElseThrow();
    }

    private void insertEvent(long depositId, String eventType, Long actorUserId, String detail, long nowEpochSeconds) {
        em.createNativeQuery("""
                INSERT INTO deposit_events(deposit_id, event_type, actor_user_id, detail, created_at)
                VALUES(?1, ?2, ?3, ?4, ?5)
                """)
                .setParameter(1, depositId)
                .setParameter(2, eventType)
                .setParameter(3, actorUserId)
                .setParameter(4, detail)
                .setParameter(5, nowEpochSeconds)
                .executeUpdate();
    }

    private void audit(long actorUserId, String action, String entityType, String entityKey, String summary, long nowEpochSeconds) {
        em.createNativeQuery("""
                INSERT INTO audit_logs(actor_user_id, action, entity_type, entity_key, summary, created_at)
                VALUES(?1, ?2, ?3, ?4, ?5, ?6)
                """)
                .setParameter(1, actorUserId)
                .setParameter(2, action)
                .setParameter(3, entityType)
                .setParameter(4, entityKey)
                .setParameter(5, summary)
                .setParameter(6, nowEpochSeconds)
                .executeUpdate();
    }

    private static DepositOrder map(Object[] r) {
        return new DepositOrder(
                ((Number) r[0]).longValue(),
                (String) r[1],
                ((Number) r[2]).longValue(),
                (String) r[3],
                ((Number) r[4]).longValue(),
                (String) r[5],
                ((Number) r[6]).longValue(),
                (String) r[7],
                (String) r[8],
                (String) r[9],
                (String) r[10],
                (String) r[11],
                (String) r[12],
                (String) r[13],
                (String) r[14],
                (String) r[15],
                (String) r[16],
                (String) r[17],
                (String) r[18],
                ((Number) r[19]).longValue(),
                ((Number) r[20]).longValue(),
                r[21] == null ? null : ((Number) r[21]).longValue(),
                r[22] == null ? null : ((Number) r[22]).longValue(),
                ((Number) r[23]).longValue(),
                ((Number) r[24]).longValue()
        );
    }
}
