package com.medicare.healthmetrics.adapter.out.persistence;

import com.medicare.healthmetrics.application.model.*;
import com.medicare.healthmetrics.application.port.out.HealthMetricRepository;
import com.medicare.healthmetrics.domain.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Repository
@Transactional(readOnly = true)
public class JpaHealthMetricStore implements HealthMetricRepository {
    @PersistenceContext EntityManager em;

    @Override
    @Transactional
    public HealthMetric create(long patientId, HealthMetricMeasurement measurement, long now) {
        em.createNativeQuery("insert into health_metrics(patient_id,metric_type,value_primary,value_secondary,unit,measured_at,note,version,visible,created_at,updated_at) " +
                        "values((select id from patients where user_id=?1),?2,?3,?4,?5,?6,?7,0,1,?8,?8)")
                .setParameter(1, patientId).setParameter(2, measurement.metricType()).setParameter(3, measurement.valuePrimary())
                .setParameter(4, measurement.valueSecondary()).setParameter(5, measurement.unit()).setParameter(6, measurement.measuredAt())
                .setParameter(7, measurement.note()).setParameter(8, now).executeUpdate();
        long id = lastId();
        revision(id, 0, "created", measurement, patientId, now);
        em.flush();
        return readAny(patientId, id);
    }

    @Override
    public HealthMetricPage list(long patientId, HealthMetricFilter filter, int page, int size) {
        StringBuilder sql = new StringBuilder("select id,patient_id,metric_type,value_primary,value_secondary,unit,measured_at,note,version,visible,created_at,updated_at from health_metrics where patient_id=(select id from patients where user_id=?1) and visible=1");
        if (filter.metricType() != null) sql.append(" and metric_type=?2");
        if (filter.from() != null) sql.append(" and measured_at>=?3");
        if (filter.to() != null) sql.append(" and measured_at<=?4");
        sql.append(" order by measured_at desc,id desc");
        var query = em.createNativeQuery(sql.toString()).setParameter(1, patientId);
        if (filter.metricType() != null) query.setParameter(2, filter.metricType());
        if (filter.from() != null) query.setParameter(3, filter.from());
        if (filter.to() != null) query.setParameter(4, filter.to());
        List<?> rows = query.setFirstResult(page * size).setMaxResults(size).getResultList();
        List<HealthMetric> items = rows.stream().map(row -> metric((Object[]) row)).toList();
        StringBuilder countSql = new StringBuilder("select count(*) from health_metrics where patient_id=(select id from patients where user_id=?1) and visible=1");
        if (filter.metricType() != null) countSql.append(" and metric_type=?2");
        if (filter.from() != null) countSql.append(" and measured_at>=?3");
        if (filter.to() != null) countSql.append(" and measured_at<=?4");
        var count = em.createNativeQuery(countSql.toString()).setParameter(1, patientId);
        if (filter.metricType() != null) count.setParameter(2, filter.metricType());
        if (filter.from() != null) count.setParameter(3, filter.from());
        if (filter.to() != null) count.setParameter(4, filter.to());
        return new HealthMetricPage(items, page, size, ((Number) count.getSingleResult()).longValue());
    }

    @Override
    public Optional<HealthMetric> find(long patientId, long id) {
        List<?> rows = em.createNativeQuery(select() + " where patient_id=(select id from patients where user_id=?1) and id=?2 and visible=1")
                .setParameter(1, patientId).setParameter(2, id).getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(metric((Object[]) rows.getFirst()));
    }

    @Override
    @Transactional
    public HealthMetric update(long patientId, long id, long version, HealthMetricMeasurement measurement, long now) {
        HealthMetric current = readAny(patientId, id);
        if (!current.visible()) throw new HealthMetricFailure("CONFLICT");
        int changed = em.createNativeQuery("update health_metrics set metric_type=?1,value_primary=?2,value_secondary=?3,unit=?4,measured_at=?5,note=?6,version=version+1,updated_at=?7 " +
                        "where id=?8 and patient_id=(select id from patients where user_id=?9) and visible=1 and version=?10")
                .setParameter(1, measurement.metricType()).setParameter(2, measurement.valuePrimary()).setParameter(3, measurement.valueSecondary())
                .setParameter(4, measurement.unit()).setParameter(5, measurement.measuredAt()).setParameter(6, measurement.note())
                .setParameter(7, now).setParameter(8, id).setParameter(9, patientId).setParameter(10, version).executeUpdate();
        if (changed != 1) throw new HealthMetricFailure("CONFLICT");
        revision(id, version + 1, "updated", measurement, patientId, now);
        em.flush();
        return readAny(patientId, id);
    }

    @Override
    @Transactional
    public HealthMetric hide(long patientId, long id, long now) {
        HealthMetric current = readAny(patientId, id);
        if (!current.visible()) return current;
        int changed = em.createNativeQuery("update health_metrics set visible=0,version=version+1,updated_at=?1 where id=?2 and patient_id=(select id from patients where user_id=?3) and visible=1 and version=?4")
                .setParameter(1, now).setParameter(2, id).setParameter(3, patientId).setParameter(4, current.version()).executeUpdate();
        if (changed != 1) throw new HealthMetricFailure("CONFLICT");
        revision(id, current.version() + 1, "hidden", current.measurement(), patientId, now);
        em.flush();
        return readAny(patientId, id);
    }

    private HealthMetric readAny(long patientId, long id) {
        List<?> rows = em.createNativeQuery(select() + " where patient_id=(select id from patients where user_id=?1) and id=?2")
                .setParameter(1, patientId).setParameter(2, id).getResultList();
        if (rows.isEmpty()) throw new HealthMetricFailure("NOT_FOUND");
        return metric((Object[]) rows.getFirst());
    }

    private String select() {
        return "select id,patient_id,metric_type,value_primary,value_secondary,unit,measured_at,note,version,visible,created_at,updated_at from health_metrics";
    }

    private void revision(long metricId, long version, String action, HealthMetricMeasurement m, long recordedBy, long now) {
        em.createNativeQuery("insert into health_metric_revisions(metric_id,version,action,metric_type,value_primary,value_secondary,unit,measured_at,note,recorded_by,recorded_at) " +
                        "values(?1,?2,?3,?4,?5,?6,?7,?8,?9,?10,?11)")
                .setParameter(1, metricId).setParameter(2, version).setParameter(3, action).setParameter(4, m.metricType())
                .setParameter(5, m.valuePrimary()).setParameter(6, m.valueSecondary()).setParameter(7, m.unit()).setParameter(8, m.measuredAt())
                .setParameter(9, m.note()).setParameter(10, recordedBy).setParameter(11, now).executeUpdate();
    }

    private HealthMetric metric(Object[] r) {
        return new HealthMetric(((Number) r[0]).longValue(), ((Number) r[1]).longValue(),
                new HealthMetricMeasurement((String) r[2], decimal(r[3]), decimal(r[4]), (String) r[5],
                        ((Number) r[6]).longValue(), (String) r[7]), ((Number) r[8]).longValue(),
                ((Number) r[9]).intValue() == 1, ((Number) r[10]).longValue(), ((Number) r[11]).longValue());
    }

    private BigDecimal decimal(Object value) { return value == null ? null : new BigDecimal(value.toString()); }
    private long lastId() { return ((Number) em.createNativeQuery("select last_insert_rowid()").getSingleResult()).longValue(); }
}
