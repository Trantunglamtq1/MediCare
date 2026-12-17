package com.medicare.notifications.adapter.out.persistence;

import com.medicare.notifications.application.model.NotificationPreferences;
import com.medicare.notifications.application.port.out.NotificationPreferencesRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public class JpaNotificationPreferenceStore implements NotificationPreferencesRepository {
    @PersistenceContext EntityManager em;

    @Override
    public Optional<NotificationPreferences> find(long userId) {
        List<?> rows = em.createNativeQuery("select user_id,in_app_enabled,push_enabled,email_enabled,sms_enabled,updated_at from notification_preferences where user_id=?1")
                .setParameter(1, userId).getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(view((Object[]) rows.getFirst()));
    }

    @Override
    @Transactional
    public NotificationPreferences save(NotificationPreferences preferences) {
        em.createNativeQuery("insert into notification_preferences(user_id,in_app_enabled,push_enabled,email_enabled,sms_enabled,updated_at) values(?1,?2,?3,?4,?5,?6) " +
                        "on conflict(user_id) do update set in_app_enabled=excluded.in_app_enabled,push_enabled=excluded.push_enabled,email_enabled=excluded.email_enabled,sms_enabled=excluded.sms_enabled,updated_at=excluded.updated_at")
                .setParameter(1, preferences.userId()).setParameter(2, preferences.inAppEnabled() ? 1 : 0)
                .setParameter(3, preferences.pushEnabled() ? 1 : 0).setParameter(4, preferences.emailEnabled() ? 1 : 0)
                .setParameter(5, preferences.smsEnabled() ? 1 : 0).setParameter(6, preferences.updatedAt()).executeUpdate();
        em.flush();
        return find(preferences.userId()).orElseThrow();
    }

    private NotificationPreferences view(Object[] row) {
        return new NotificationPreferences(((Number) row[0]).longValue(), ((Number) row[1]).intValue() == 1,
                ((Number) row[2]).intValue() == 1, ((Number) row[3]).intValue() == 1,
                ((Number) row[4]).intValue() == 1, ((Number) row[5]).longValue());
    }
}
