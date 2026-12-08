package com.medicare.notifications.adapter.out.persistence;

import com.medicare.notifications.application.model.NotificationDevice;
import com.medicare.notifications.application.port.out.NotificationDeviceRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Repository
@Transactional(readOnly = true)
public class JpaNotificationDeviceStore implements NotificationDeviceRepository {
    @PersistenceContext EntityManager em;

    @Override
    @Transactional
    public NotificationDevice register(long userId, String platform, String tokenDigest, long now) {
        em.createNativeQuery("insert into notification_devices(user_id,platform,token_digest,active,created_at,last_seen_at) values(?1,?2,?3,1,?4,?4) " +
                        "on conflict(user_id,token_digest) do update set platform=excluded.platform,active=1,last_seen_at=excluded.last_seen_at,revoked_at=null")
                .setParameter(1, userId).setParameter(2, platform).setParameter(3, tokenDigest).setParameter(4, now).executeUpdate();
        em.flush();
        List<?> rows = em.createNativeQuery("select id,platform,active,created_at,last_seen_at from notification_devices where user_id=?1 and token_digest=?2")
                .setParameter(1, userId).setParameter(2, tokenDigest).getResultList();
        return view((Object[]) rows.getFirst());
    }

    @Override
    public boolean hasActive(long userId) {
        Number count = (Number) em.createNativeQuery("select count(*) from notification_devices where user_id=?1 and active=1 and revoked_at is null")
                .setParameter(1, userId).getSingleResult();
        return count.longValue() > 0;
    }

    @Override
    @Transactional
    public boolean revoke(long userId, long id, long now) {
        int changed = em.createNativeQuery("update notification_devices set active=0,revoked_at=?,last_seen_at=? where user_id=? and id=? and active=1")
                .setParameter(1, now).setParameter(2, now).setParameter(3, userId).setParameter(4, id).executeUpdate();
        em.flush();
        return changed == 1;
    }

    private NotificationDevice view(Object[] row) {
        return new NotificationDevice(((Number) row[0]).longValue(), (String) row[1], ((Number) row[2]).intValue() == 1,
                ((Number) row[3]).longValue(), ((Number) row[4]).longValue());
    }
}
