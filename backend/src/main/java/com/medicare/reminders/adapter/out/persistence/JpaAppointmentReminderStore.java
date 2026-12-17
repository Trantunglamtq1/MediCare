package com.medicare.reminders.adapter.out.persistence;

import com.medicare.reminders.application.model.*;
import com.medicare.reminders.application.port.out.AppointmentReminderRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Repository
@Transactional(readOnly = true)
public class JpaAppointmentReminderStore implements AppointmentReminderRepository {
    @PersistenceContext EntityManager em;

    @Override
    public AppointmentReminderSettings settings(long userId) {
        List<?> rows = em.createNativeQuery("select user_id,enabled,timezone,lead_minutes,updated_at from appointment_reminder_settings where user_id=?1")
                .setParameter(1, userId).getResultList();
        if (rows.isEmpty()) return new AppointmentReminderSettings(userId, false, "UTC", 1440, now());
        Object[] r = (Object[]) rows.getFirst();
        return new AppointmentReminderSettings(((Number) r[0]).longValue(), ((Number) r[1]).intValue() == 1,
                (String) r[2], ((Number) r[3]).intValue(), ((Number) r[4]).longValue());
    }

    @Override
    @Transactional
    public AppointmentReminderSettings saveSettings(AppointmentReminderSettings value) {
        em.createNativeQuery("insert into appointment_reminder_settings(user_id,enabled,timezone,lead_minutes,updated_at) values(?1,?2,?3,?4,?5) " +
                        "on conflict(user_id) do update set enabled=excluded.enabled,timezone=excluded.timezone,lead_minutes=excluded.lead_minutes,updated_at=excluded.updated_at")
                .setParameter(1, value.userId()).setParameter(2, value.enabled() ? 1 : 0)
                .setParameter(3, value.timezone()).setParameter(4, value.leadMinutes()).setParameter(5, value.updatedAt())
                .executeUpdate();
        em.flush();
        return settings(value.userId());
    }

    @Override
    public List<Long> enabledUsers() {
        return ((List<?>) em.createNativeQuery("select user_id from appointment_reminder_settings where enabled=1 order by user_id").getResultList())
                .stream().map(value -> ((Number) value).longValue()).toList();
    }

    @Override
    @Transactional
    public ReminderReconciliation reconcile(long userId, long now) {
        AppointmentReminderSettings setting = settings(userId);
        Map<String, Source> active = new LinkedHashMap<>();
        if (setting.enabled()) {
            for (Object row : sourceRows(userId, now)) {
                Object[] r = (Object[]) row;
                String type = (String) r[0];
                long sourceId = ((Number) r[1]).longValue();
                long starts = ((Number) r[2]).longValue();
                String key = key(type, sourceId, starts, setting.leadMinutes());
                active.put(key, new Source(type, sourceId, starts, key));
                upsert(userId, setting, active.get(key), now);
            }
        }

        List<String> cancelled = new ArrayList<>();
        List<?> existing = em.createNativeQuery("select id,dedup_key,notification_id from appointment_reminders where user_id=?1 and status!='cancelled'")
                .setParameter(1, userId).getResultList();
        for (Object row : existing) {
            Object[] r = (Object[]) row;
            String dedup = (String) r[1];
            if (!active.containsKey(dedup)) {
                em.createNativeQuery("update appointment_reminders set status='cancelled',cancelled_at=?1,updated_at=?1 where id=?2 and status!='cancelled'")
                        .setParameter(1, now).setParameter(2, ((Number) r[0]).longValue()).executeUpdate();
                if (r[2] != null) cancelled.add(dedup);
            }
        }

        List<ReminderCandidate> due = ((List<?>) em.createNativeQuery("select id,user_id,source_type,source_id,source_starts_at,reminder_at,timezone,lead_minutes,dedup_key,notification_id " +
                        "from appointment_reminders where user_id=?1 and status='scheduled' and notification_id is null and reminder_at<=?2 order by reminder_at,id limit 100")
                .setParameter(1, userId).setParameter(2, now).getResultList()).stream().map(row -> candidate((Object[]) row)).toList();
        em.flush();
        return new ReminderReconciliation(due, cancelled);
    }

    @Override
    public ReminderPage list(long userId, int page, int size) {
        List<?> rows = em.createNativeQuery("select id,user_id,source_type,source_id,source_starts_at,reminder_at,timezone,lead_minutes,status,notification_id,created_at,updated_at " +
                        "from appointment_reminders where user_id=?1 order by reminder_at,id")
                .setParameter(1, userId).setFirstResult(page * size).setMaxResults(size).getResultList();
        List<AppointmentReminder> items = rows.stream().map(row -> view((Object[]) row)).toList();
        long total = ((Number) em.createNativeQuery("select count(*) from appointment_reminders where user_id=?1").setParameter(1, userId).getSingleResult()).longValue();
        return new ReminderPage(items, page, size, total);
    }

    @Override
    @Transactional
    public void markEnqueued(long reminderId, long notificationId, long now) {
        em.createNativeQuery("update appointment_reminders set status='enqueued',notification_id=?,updated_at=? where id=? and status='scheduled'")
                .setParameter(1, notificationId).setParameter(2, now).setParameter(3, reminderId).executeUpdate();
        em.flush();
    }

    private List<?> sourceRows(long userId, long now) {
        return em.createNativeQuery("select 'appointment',a.id,a.starts_at from appointments a join patients p on p.id=a.patient_id " +
                        "where p.user_id=?1 and a.status in ('booked','confirmed') and a.starts_at>?2 " +
                        "union all select 'follow_up',f.id,f.starts_at from follow_up_orders f join patients p on p.id=f.patient_id " +
                        "where p.user_id=?1 and f.starts_at>?2 order by 3,2")
                .setParameter(1, userId).setParameter(2, now).getResultList();
    }

    private void upsert(long userId, AppointmentReminderSettings setting, Source source, long now) {
        long reminderAt = source.startsAt - setting.leadMinutes() * 60L;
        em.createNativeQuery("insert into appointment_reminders(user_id,source_type,source_id,source_starts_at,reminder_at,timezone,lead_minutes,dedup_key,status,created_at,updated_at) " +
                        "values(?1,?2,?3,?4,?5,?6,?7,?8,'scheduled',?9,?9) " +
                        "on conflict(dedup_key) do update set reminder_at=excluded.reminder_at,timezone=excluded.timezone,lead_minutes=excluded.lead_minutes," +
                        "status=case when appointment_reminders.status='enqueued' then 'enqueued' else 'scheduled' end," +
                        "notification_id=case when appointment_reminders.status='enqueued' then appointment_reminders.notification_id else null end," +
                        "cancelled_at=null,updated_at=excluded.updated_at")
                .setParameter(1, userId).setParameter(2, source.type).setParameter(3, source.id).setParameter(4, source.startsAt)
                .setParameter(5, reminderAt).setParameter(6, setting.timezone()).setParameter(7, setting.leadMinutes())
                .setParameter(8, source.dedupKey).setParameter(9, now).executeUpdate();
    }

    private ReminderCandidate candidate(Object[] r) {
        return new ReminderCandidate(((Number) r[0]).longValue(), ((Number) r[1]).longValue(), (String) r[2],
                ((Number) r[3]).longValue(), ((Number) r[4]).longValue(), ((Number) r[5]).longValue(),
                (String) r[6], ((Number) r[7]).intValue(), (String) r[8], number(r[9]));
    }

    private AppointmentReminder view(Object[] r) {
        return new AppointmentReminder(((Number) r[0]).longValue(), ((Number) r[1]).longValue(), (String) r[2],
                ((Number) r[3]).longValue(), ((Number) r[4]).longValue(), ((Number) r[5]).longValue(),
                (String) r[6], ((Number) r[7]).intValue(), (String) r[8], number(r[9]),
                ((Number) r[10]).longValue(), ((Number) r[11]).longValue());
    }

    private Long number(Object value) { return value == null ? null : ((Number) value).longValue(); }
    private long now() { return System.currentTimeMillis() / 1000; }
    private String key(String type, long id, long starts, int lead) { return "appointment-reminder:" + type + ":" + id + ":" + starts + ":" + lead; }
    private record Source(String type, long id, long startsAt, String dedupKey) {}
}
