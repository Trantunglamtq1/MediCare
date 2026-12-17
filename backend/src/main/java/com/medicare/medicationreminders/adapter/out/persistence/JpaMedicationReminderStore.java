package com.medicare.medicationreminders.adapter.out.persistence;

import com.medicare.medicationreminders.application.model.*;
import com.medicare.medicationreminders.application.port.out.MedicationReminderRepository;
import com.medicare.medicationreminders.domain.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Repository
@Transactional(readOnly = true)
public class JpaMedicationReminderStore implements MedicationReminderRepository {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    @PersistenceContext EntityManager em;

    @Override
    public MedicationReminderPage list(long userId, int page, int size) {
        Long pid = findPatientProfileId(userId);
        if (pid == null) return new MedicationReminderPage(List.of(), page, size, 0);
        List<?> rows = em.createNativeQuery("select p.id,p.patient_id,p.medication_id,p.prescription_item_id,m.code,m.name,p.dose_text,p.starts_on,p.ends_on,p.timezone,p.status " +
                        "from medication_plans p join medications m on m.id=p.medication_id where p.patient_id=?1 order by p.starts_on desc,p.id desc")
                .setParameter(1, pid).setFirstResult(page * size).setMaxResults(size).getResultList();
        List<MedicationReminderPlan> items = rows.stream().map(row -> plan((Object[]) row)).toList();
        long total = ((Number) em.createNativeQuery("select count(*) from medication_plans where patient_id=?1")
                .setParameter(1, pid).getSingleResult()).longValue();
        return new MedicationReminderPage(items, page, size, total);
    }

    @Override
    public MedicationReminderPlan find(long userId, long planId) {
        long pid = requirePatientProfileId(userId);
        List<?> rows = em.createNativeQuery("select p.id,p.patient_id,p.medication_id,p.prescription_item_id,m.code,m.name,p.dose_text,p.starts_on,p.ends_on,p.timezone,p.status " +
                        "from medication_plans p join medications m on m.id=p.medication_id where p.patient_id=?1 and p.id=?2")
                .setParameter(1, pid).setParameter(2, planId).getResultList();
        if (rows.isEmpty()) throw new MedicationReminderFailure("NOT_FOUND");
        return plan((Object[]) rows.getFirst());
    }

    @Override
    @Transactional
    public MedicationReminderPlan create(long userId, MedicationReminderPlanDraft draft) {
        long pid = requirePatientProfileId(userId);
        activeMedication(draft.medicationId());
        String dose = draft.doseText();
        if (draft.prescriptionItemId() != null) {
            dose = prescriptionDose(pid, draft.prescriptionItemId(), draft.medicationId());
        }
        if (dose == null || dose.isBlank()) throw new MedicationReminderFailure("INVALID_INPUT");
        em.createNativeQuery("insert into medication_plans(patient_id,medication_id,prescription_item_id,dose_text,starts_on,ends_on,timezone,status) " +
                        "values(?1,?2,?3,?4,?5,?6,?7,'active')")
                .setParameter(1, pid).setParameter(2, draft.medicationId())
                .setParameter(3, draft.prescriptionItemId()).setParameter(4, dose.trim())
                .setParameter(5, draft.startsOn().toString()).setParameter(6, draft.endsOn() == null ? null : draft.endsOn().toString())
                .setParameter(7, draft.timezone()).executeUpdate();
        long id = lastId();
        insertTimes(id, draft.times());
        em.flush();
        return find(userId, id);
    }

    @Override
    @Transactional
    public MedicationReminderPlan update(long userId, long planId, MedicationReminderPlanDraft draft, String status) {
        long pid = requirePatientProfileId(userId);
        find(userId, planId);
        // The identity and dose are already frozen by the existing plan. A later
        // schedule/status change must not depend on the prescription still being active.
        String dose = draft.doseText();
        if (dose == null || dose.isBlank()) throw new MedicationReminderFailure("INVALID_INPUT");
        int changed = em.createNativeQuery("update medication_plans set starts_on=?1,ends_on=?2,timezone=?3,status=?4 where id=?5 and patient_id=?6")
                .setParameter(1, draft.startsOn().toString()).setParameter(2, draft.endsOn() == null ? null : draft.endsOn().toString())
                .setParameter(3, draft.timezone()).setParameter(4, status).setParameter(5, planId).setParameter(6, pid)
                .executeUpdate();
        if (changed != 1) throw new MedicationReminderFailure("NOT_FOUND");
        em.createNativeQuery("delete from medication_plan_times where plan_id=?1").setParameter(1, planId).executeUpdate();
        insertTimes(planId, draft.times());
        em.flush();
        return find(userId, planId);
    }

    @Override
    @Transactional
    public MedicationReminderPlan stop(long userId, long planId) {
        long pid = requirePatientProfileId(userId);
        int changed = em.createNativeQuery("update medication_plans set status='completed' where id=?1 and patient_id=?2 and status!='completed'")
                .setParameter(1, planId).setParameter(2, pid).executeUpdate();
        if (changed == 0) find(userId, planId);
        em.flush();
        return find(userId, planId);
    }

    @Override
    public boolean hasIntakes(long userId, long planId) {
        long pid = requirePatientProfileId(userId);
        return ((Number) em.createNativeQuery("select count(*) from medication_intakes i join medication_plans p on p.id=i.plan_id " +
                        "where p.patient_id=?1 and p.id=?2").setParameter(1, pid).setParameter(2, planId).getSingleResult()).longValue() > 0;
    }

    @Override
    @Transactional
    public MedicationIntake recordIntake(long userId, long planId, long scheduledAt, String status, long now) {
        MedicationReminderPlan plan = find(userId, planId);
        List<?> existing = em.createNativeQuery("select id,plan_id,scheduled_at,status,taken_at,dose_snapshot,recorded_by,created_at " +
                        "from medication_intakes where plan_id=?1 and scheduled_at=?2")
                .setParameter(1, planId).setParameter(2, scheduledAt).getResultList();
        if (!existing.isEmpty()) {
            MedicationIntake value = intake((Object[]) existing.getFirst());
            if (!value.status().equals(status)) throw new MedicationReminderFailure("CONFLICT");
            return value;
        }
        em.createNativeQuery("insert into medication_intakes(plan_id,scheduled_at,status,taken_at,dose_snapshot,recorded_by,created_at) " +
                        "values(?1,?2,?3,?4,?5,?6,?7)")
                .setParameter(1, planId).setParameter(2, scheduledAt).setParameter(3, status)
                .setParameter(4, "taken".equals(status) ? now : null).setParameter(5, plan.doseText())
                .setParameter(6, userId).setParameter(7, now).executeUpdate();
        em.flush();
        return intake((Object[]) em.createNativeQuery("select id,plan_id,scheduled_at,status,taken_at,dose_snapshot,recorded_by,created_at " +
                        "from medication_intakes where plan_id=?1 and scheduled_at=?2")
                .setParameter(1, planId).setParameter(2, scheduledAt).getResultList().getFirst());
    }

    @Override
    public MedicationIntakePage listIntakes(long userId, long planId, int page, int size) {
        long pid = requirePatientProfileId(userId);
        List<?> rows = em.createNativeQuery("select i.id,i.plan_id,i.scheduled_at,i.status,i.taken_at,i.dose_snapshot,i.recorded_by,i.created_at " +
                        "from medication_intakes i join medication_plans p on p.id=i.plan_id where p.patient_id=?1 and p.id=?2 " +
                        "order by i.scheduled_at desc,i.id desc")
                .setParameter(1, pid).setParameter(2, planId).setFirstResult(page * size).setMaxResults(size).getResultList();
        List<MedicationIntake> items = rows.stream().map(row -> intake((Object[]) row)).toList();
        long total = ((Number) em.createNativeQuery("select count(*) from medication_intakes i join medication_plans p on p.id=i.plan_id " +
                        "where p.patient_id=?1 and p.id=?2").setParameter(1, pid).setParameter(2, planId).getSingleResult()).longValue();
        return new MedicationIntakePage(items, page, size, total);
    }

    @Override
    public List<MedicationReminderCandidate> dueCandidates(long now, int limit) {
        List<?> rows = em.createNativeQuery("select p.id,pt.user_id,m.name,p.dose_text,p.starts_on,p.ends_on,p.timezone,t.local_time,t.weekdays_mask " +
                        "from medication_plans p join patients pt on pt.id=p.patient_id join medications m on m.id=p.medication_id " +
                        "join medication_plan_times t on t.plan_id=p.id where p.status='active' and pt.user_id is not null")
                .setMaxResults(5000).getResultList();
        List<MedicationReminderCandidate> result = new ArrayList<>();
        for (Object row : rows) {
            Object[] r = (Object[]) row;
            long planId = ((Number) r[0]).longValue();
            long patientId = ((Number) r[1]).longValue();
            ZoneId zone = ZoneId.of((String) r[6]);
            LocalDate today = Instant.ofEpochSecond(now).atZone(zone).toLocalDate();
            LocalDate starts = LocalDate.parse((String) r[4], DATE);
            LocalDate ends = r[5] == null ? null : LocalDate.parse((String) r[5], DATE);
            LocalTime time = LocalTime.parse((String) r[7], TIME);
            for (LocalDate date : List.of(today.minusDays(1), today)) {
                if (date.isBefore(starts) || (ends != null && date.isAfter(ends))) continue;
                int bit = 1 << (date.getDayOfWeek().getValue() - 1);
                int mask = ((Number) r[8]).intValue();
                if ((mask & bit) == 0) continue;
                long scheduledAt = ZonedDateTime.of(date, time, zone).toEpochSecond();
                if (scheduledAt > now || hasIntake(planId, scheduledAt)) continue;
                result.add(new MedicationReminderCandidate(planId, patientId, scheduledAt, (String) r[2],
                        (String) r[3], "medication-reminder:" + planId + ":" + scheduledAt));
                if (result.size() >= limit) return result;
            }
        }
        return result;
    }

    @Override
    public List<String> pendingNotificationKeys(long patientId, long planId) {
        return ((List<?>) em.createNativeQuery("select dedup_key from notifications where user_id=?1 and status='pending' " +
                        "and cancelled_at is null and dedup_key like ?2")
                .setParameter(1, patientId).setParameter(2, "medication-reminder:" + planId + ":%").getResultList())
                .stream().map(String.class::cast).toList();
    }

    private boolean hasIntake(long planId, long scheduledAt) {
        return ((Number) em.createNativeQuery("select count(*) from medication_intakes where plan_id=?1 and scheduled_at=?2")
                .setParameter(1, planId).setParameter(2, scheduledAt).getSingleResult()).longValue() > 0;
    }

    private MedicationReminderPlan plan(Object[] r) {
        long id = ((Number) r[0]).longValue();
        List<?> times = em.createNativeQuery("select id,local_time,weekdays_mask from medication_plan_times where plan_id=?1 order by local_time,id")
                .setParameter(1, id).getResultList();
        return new MedicationReminderPlan(id, ((Number) r[1]).longValue(), ((Number) r[2]).longValue(), number(r[3]),
                (String) r[4], (String) r[5], (String) r[6], LocalDate.parse((String) r[7], DATE),
                r[8] == null ? null : LocalDate.parse((String) r[8], DATE), (String) r[9], (String) r[10],
                times.stream().map(value -> { Object[] x = (Object[]) value; return new MedicationReminderTime(((Number) x[0]).longValue(), (String) x[1], ((Number) x[2]).intValue()); }).toList());
    }

    private MedicationIntake intake(Object[] r) {
        return new MedicationIntake(((Number) r[0]).longValue(), ((Number) r[1]).longValue(), ((Number) r[2]).longValue(),
                (String) r[3], number(r[4]), (String) r[5], ((Number) r[6]).longValue(), ((Number) r[7]).longValue());
    }

    private MedicationInfo activeMedication(long id) {
        List<?> rows = em.createNativeQuery("select id,code,name from medications where id=?1 and is_active=1")
                .setParameter(1, id).getResultList();
        if (rows.isEmpty()) throw new MedicationReminderFailure("INVALID_INPUT");
        Object[] r = (Object[]) rows.getFirst();
        return new MedicationInfo(((Number) r[0]).longValue(), (String) r[1], (String) r[2]);
    }

    private String prescriptionDose(long patientId, long itemId, long medicationId) {
        List<?> rows = em.createNativeQuery("select pi.dose_text from prescription_items pi join prescriptions p on p.id=pi.prescription_id " +
                        "where pi.id=?1 and pi.patient_id=?2 and pi.medication_id=?3 and p.patient_id=pi.patient_id and p.status='active'")
                .setParameter(1, itemId).setParameter(2, patientId).setParameter(3, medicationId).getResultList();
        if (rows.isEmpty()) throw new MedicationReminderFailure("INVALID_INPUT");
        return (String) rows.getFirst();
    }

    private void insertTimes(long planId, List<MedicationReminderTime> times) {
        for (var time : times) {
            em.createNativeQuery("insert into medication_plan_times(plan_id,local_time,weekdays_mask) values(?1,?2,?3)")
                    .setParameter(1, planId).setParameter(2, time.localTime()).setParameter(3, time.weekdaysMask()).executeUpdate();
        }
    }

    private Long findPatientProfileId(long userId) {
        List<?> rows = em.createNativeQuery("select id from patients where user_id=?1 order by id limit 1")
                .setParameter(1, userId).getResultList();
        return rows.isEmpty() ? null : ((Number) rows.getFirst()).longValue();
    }

    private long requirePatientProfileId(long userId) {
        Long pid = findPatientProfileId(userId);
        if (pid == null) throw new MedicationReminderFailure("NOT_FOUND");
        return pid;
    }

    private long lastId() { return ((Number) em.createNativeQuery("select last_insert_rowid()").getSingleResult()).longValue(); }
    private Long number(Object value) { return value == null ? null : ((Number) value).longValue(); }
    private record MedicationInfo(long id, String code, String name) {}
}
