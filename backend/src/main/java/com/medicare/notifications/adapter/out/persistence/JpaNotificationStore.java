package com.medicare.notifications.adapter.out.persistence;

import com.medicare.notifications.application.model.*;
import com.medicare.notifications.application.port.out.NotificationRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaNotificationStore implements NotificationRepository {
    @PersistenceContext EntityManager em;

    @Override
    public NotificationPage list(long userId, int page, int size) {
        List<?> rows = em.createNativeQuery("select id,kind,channel,title,body,status,attempts,scheduled_at,sent_at,read_at,created_at from notifications where user_id=?1 order by created_at desc,id desc")
                .setParameter(1, userId).setFirstResult(page * size).setMaxResults(size).getResultList();
        List<Notification> items = rows.stream().map(row -> view((Object[]) row)).toList();
        long total = ((Number) em.createNativeQuery("select count(*) from notifications where user_id=?1").setParameter(1, userId).getSingleResult()).longValue();
        return new NotificationPage(items, page, size, total);
    }

    @Override
    public Optional<Notification> find(long userId, long id) {
        List<?> rows = em.createNativeQuery("select id,kind,channel,title,body,status,attempts,scheduled_at,sent_at,read_at,created_at from notifications where user_id=?1 and id=?2")
                .setParameter(1, userId).setParameter(2, id).getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(view((Object[]) rows.getFirst()));
    }

    @Override
    @Transactional
    public Optional<Notification> markRead(long userId, long id, long now) {
        int changed = em.createNativeQuery("update notifications set read_at=coalesce(read_at,?1),updated_at=?1 where user_id=?2 and id=?3")
                .setParameter(1, now).setParameter(2, userId).setParameter(3, id).executeUpdate();
        em.flush();
        return changed == 0 ? Optional.empty() : find(userId, id);
    }

    @Override
    @Transactional
    public Optional<Notification> enqueue(NotificationIntent intent) {
        if (intent.dedupKey() != null) {
            List<?> existing = em.createNativeQuery("select id,kind,channel,title,body,status,attempts,scheduled_at,sent_at,read_at,created_at from notifications where dedup_key=?1")
                    .setParameter(1, intent.dedupKey()).getResultList();
            if (!existing.isEmpty()) return Optional.of(view((Object[]) existing.getFirst()));
        }
        em.createNativeQuery("insert into notifications(user_id,kind,channel,title,body,status,attempts,scheduled_at,created_at,dedup_key,updated_at) values(?1,?2,?3,?4,?5,'pending',0,?6,?7,?8,?7)")
                .setParameter(1, intent.userId()).setParameter(2, intent.kind()).setParameter(3, intent.channel())
                .setParameter(4, intent.title()).setParameter(5, intent.body()).setParameter(6, intent.scheduledAt())
                .setParameter(7, intent.createdAt()).setParameter(8, intent.dedupKey()).executeUpdate();
        em.flush();
        Number id = (Number) em.createNativeQuery("select last_insert_rowid()").getSingleResult();
        return find(intent.userId(), id.longValue());
    }

    @Override
    public List<PendingNotification> due(long now, int limit) {
        return ((List<?>) em.createNativeQuery("select id,user_id,channel,title,body,attempts from notifications where status='pending' and cancelled_at is null and scheduled_at<=?1 and attempts<3 order by scheduled_at,id limit ?2")
                .setParameter(1, now).setParameter(2, limit).getResultList()).stream().map(row -> {
                    Object[] r = (Object[]) row;
                    return new PendingNotification(((Number) r[0]).longValue(), ((Number) r[1]).longValue(), (String) r[2], (String) r[3], (String) r[4], ((Number) r[5]).intValue());
                }).toList();
    }

    @Override
    @Transactional
    public void markSent(long id, String providerReference, long now) {
        em.createNativeQuery("update notifications set status='sent',sent_at=?,provider_reference=?,updated_at=? where id=? and status='pending'")
                .setParameter(1, now).setParameter(2, providerReference).setParameter(3, now).setParameter(4, id).executeUpdate();
        em.flush();
    }

    @Override
    @Transactional
    public void markFailed(long id, String error, long nextAttemptAt, long now) {
        em.createNativeQuery("update notifications set status=case when attempts+1>=3 then 'failed' else 'pending' end,attempts=attempts+1,last_error=?,scheduled_at=?,updated_at=? where id=? and status='pending'")
                .setParameter(1, error).setParameter(2, nextAttemptAt).setParameter(3, now).setParameter(4, id).executeUpdate();
        em.flush();
    }

    @Override
    @Transactional
    public void cancelPending(String dedupKey, long now) {
        em.createNativeQuery("update notifications set cancelled_at=?1,updated_at=?1 where dedup_key=?2 and status='pending' and cancelled_at is null")
                .setParameter(1, now).setParameter(2, dedupKey).executeUpdate();
        em.flush();
    }

    private Notification view(Object[] r) {
        return new Notification(((Number) r[0]).longValue(), (String) r[1], (String) r[2], (String) r[3], (String) r[4],
                (String) r[5], ((Number) r[6]).intValue(), ((Number) r[7]).longValue(), number(r[8]), number(r[9]), ((Number) r[10]).longValue());
    }

    private Long number(Object value) { return value == null ? null : ((Number) value).longValue(); }
}
