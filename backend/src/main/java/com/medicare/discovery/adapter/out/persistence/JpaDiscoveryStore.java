package com.medicare.discovery.adapter.out.persistence;

import com.medicare.discovery.application.model.*;
import com.medicare.discovery.application.port.out.DiscoveryRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Repository @Transactional(readOnly = true)
public class JpaDiscoveryStore implements DiscoveryRepository {
    @PersistenceContext private EntityManager em;
    private static final String DOCTOR_FROM = " from doctors d join users u on u.id=d.user_id ";
    private static final String DOCTOR_VISIBLE = " d.is_active=1 and u.status='active'"
            + " and exists(select 1 from user_roles ur join roles r on r.id=ur.role_id"
            + " where ur.user_id=u.id and r.code='doctor')"
            + " and exists(select 1 from doctor_clinics dc join clinics c on c.id=dc.clinic_id"
            + " where dc.doctor_id=d.id and dc.is_active=1 and c.is_active=1)";
    private static final String DOCTOR_SELECT = "select d.id,u.full_name,d.license_number,d.biography";

    @Override public SearchPage<SpecialtySummary> specialties(int page, int size, String query) {
        String where = " where instr(lower(s.name),:q)>0 or instr(lower(s.code),:q)>0";
        Query count = em.createNativeQuery("select count(*) from specialties s" + where);
        Query rows = em.createNativeQuery("select s.id,s.code,s.name from specialties s" + where + " order by s.id");
        bindQuery(count, query); bindQuery(rows, query);
        long total = ((Number) count.getSingleResult()).longValue();
        List<?> raw = rows.setFirstResult(page * size).setMaxResults(size).getResultList();
        return new SearchPage<>(raw.stream().map(value -> {
            Object[] row = (Object[]) value;
            return new SpecialtySummary(((Number) row[0]).longValue(), (String) row[1], (String) row[2]);
        }).toList(), page, size, total);
    }
    @Override public SearchPage<ClinicSummary> clinics(int page, int size, String query) {
        String where = " where c.is_active=1 and (instr(lower(c.name),:q)>0 or instr(lower(c.code),:q)>0)";
        Query count = em.createNativeQuery("select count(*) from clinics c" + where);
        Query rows = em.createNativeQuery("select c.id,c.code,c.name,c.address,c.timezone from clinics c" + where + " order by c.id");
        bindQuery(count, query); bindQuery(rows, query);
        long total = ((Number) count.getSingleResult()).longValue();
        List<?> raw = rows.setFirstResult(page * size).setMaxResults(size).getResultList();
        return new SearchPage<>(raw.stream().map(value -> {
            Object[] row = (Object[]) value;
            return new ClinicSummary(((Number) row[0]).longValue(), (String) row[1], (String) row[2],
                    (String) row[3], (String) row[4]);
        }).toList(), page, size, total);
    }
    @Override public SearchPage<DoctorSummary> doctors(int page, int size, String query, Long specialtyId, Long clinicId) {
        String where = " where " + DOCTOR_VISIBLE + " and instr(lower(u.full_name),:q)>0";
        if (specialtyId != null) where += " and exists(select 1 from doctor_specialties ds where ds.doctor_id=d.id and ds.specialty_id=:specialty)";
        if (clinicId != null) where += " and exists(select 1 from doctor_clinics dc join clinics c on c.id=dc.clinic_id"
                + " where dc.doctor_id=d.id and dc.clinic_id=:clinic and dc.is_active=1 and c.is_active=1)";
        Query count = em.createNativeQuery("select count(*)" + DOCTOR_FROM + where);
        Query rows = em.createNativeQuery(DOCTOR_SELECT + DOCTOR_FROM + where + " order by d.id");
        for (Query request : List.of(count, rows)) {
            bindQuery(request, query);
            if (specialtyId != null) request.setParameter("specialty", specialtyId);
            if (clinicId != null) request.setParameter("clinic", clinicId);
        }
        long total = ((Number) count.getSingleResult()).longValue();
        List<?> raw = rows.setFirstResult(page * size).setMaxResults(size).getResultList();
        return new SearchPage<>(raw.stream().map(value -> doctor((Object[]) value)).toList(), page, size, total);
    }
    @Override public Optional<DoctorSummary> doctor(long id) {
        List<?> rows = em.createNativeQuery(DOCTOR_SELECT + DOCTOR_FROM + " where d.id=?1 and " + DOCTOR_VISIBLE)
                .setParameter(1, id).getResultList();
        return rows.isEmpty() ? Optional.empty() : Optional.of(doctor((Object[]) rows.getFirst()));
    }
    private DoctorSummary doctor(Object[] row) {
        long id = ((Number) row[0]).longValue();
        return new DoctorSummary(id, (String) row[1], (String) row[2], (String) row[3],
                ids("select specialty_id from doctor_specialties where doctor_id=?1 order by specialty_id", id),
                ids("select dc.clinic_id from doctor_clinics dc join clinics c on c.id=dc.clinic_id"
                        + " where dc.doctor_id=?1 and dc.is_active=1 and c.is_active=1 order by dc.clinic_id", id));
    }
    private List<Long> ids(String sql, long id) {
        return ((List<?>) em.createNativeQuery(sql).setParameter(1, id).getResultList()).stream()
                .map(value -> ((Number) value).longValue()).toList();
    }
    private void bindQuery(Query request, String value) { request.setParameter("q", value.toLowerCase(Locale.ROOT)); }
}
