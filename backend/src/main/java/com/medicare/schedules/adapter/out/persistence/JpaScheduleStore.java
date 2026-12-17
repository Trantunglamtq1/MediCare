package com.medicare.schedules.adapter.out.persistence;
import com.medicare.schedules.application.model.WorkShift;
import com.medicare.schedules.application.port.out.ScheduleRepository;
import com.medicare.schedules.domain.ScheduleFailure;
import jakarta.persistence.*; import org.springframework.stereotype.Repository; import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Repository @Transactional(readOnly=true)
public class JpaScheduleStore implements ScheduleRepository {
 @PersistenceContext EntityManager em;
 private static final String SELECT="select s.id,s.assignment_id,c.id,c.name,s.starts_at,s.ends_at,s.status from doctor_shifts s join doctor_clinics dc on dc.id=s.assignment_id join clinics c on c.id=dc.clinic_id join doctors d on d.id=dc.doctor_id join users u on u.id=d.user_id";
 private Object[] one(long actor,long id){List<?> rows=em.createNativeQuery(SELECT+" where d.user_id=?1 and s.id=?2").setParameter(1,actor).setParameter(2,id).getResultList();if(rows.isEmpty())throw new ScheduleFailure("NOT_FOUND");return (Object[])rows.getFirst();}
 private WorkShift view(Object[] r){return new WorkShift(((Number)r[0]).longValue(),((Number)r[1]).longValue(),((Number)r[2]).longValue(),(String)r[3],((Number)r[4]).longValue(),((Number)r[5]).longValue(),(String)r[6]);}
 public Optional<WorkShift> find(long actor,long id){return Optional.of(view(one(actor,id)));}
 public List<WorkShift> list(long actor,long from,long to){return ((List<?>)em.createNativeQuery(SELECT+" where d.user_id=?1 and s.status='scheduled' and s.starts_at<?3 and s.ends_at>?2 order by s.starts_at,s.id").setParameter(1,actor).setParameter(2,from).setParameter(3,to).getResultList()).stream().map(x->view((Object[])x)).toList();}
 @Transactional public WorkShift create(long actor,long clinic,long from,long to){Object[] a=assignment(actor,clinic);try{em.createNativeQuery("insert into doctor_shifts(assignment_id,starts_at,ends_at) values(?1,?2,?3)").setParameter(1,a[0]).setParameter(2,from).setParameter(3,to).executeUpdate();em.flush();}catch(RuntimeException e){throw failure(e);}return find(actor,((Number)em.createNativeQuery("select last_insert_rowid()").getSingleResult()).longValue()).orElseThrow();}
 @Transactional public WorkShift update(long actor,long id,long from,long to){one(actor,id);try{em.createNativeQuery("update doctor_shifts set starts_at=?1,ends_at=?2 where id=?3").setParameter(1,from).setParameter(2,to).setParameter(3,id).executeUpdate();em.flush();}catch(RuntimeException e){throw failure(e);}return find(actor,id).orElseThrow();}
 @Transactional public void cancel(long actor,long id){one(actor,id);try{em.createNativeQuery("update doctor_shifts set status='cancelled' where id=?1").setParameter(1,id).executeUpdate();em.flush();}catch(RuntimeException e){throw failure(e);}}
 private Object[] assignment(long actor,long clinic){List<?> r=em.createNativeQuery("select dc.id from doctor_clinics dc join doctors d on d.id=dc.doctor_id join users u on u.id=d.user_id join clinics c on c.id=dc.clinic_id where d.user_id=?1 and dc.clinic_id=?2 and dc.is_active=1 and d.is_active=1 and u.status='active' and c.is_active=1").setParameter(1,actor).setParameter(2,clinic).getResultList();if(r.isEmpty())throw new ScheduleFailure("NOT_FOUND");return new Object[]{r.getFirst()};}
 private RuntimeException failure(RuntimeException e){String m=String.valueOf(e.getMessage());return new ScheduleFailure(m.contains("shift overlap")?"CONFLICT":m.contains("cancel appointments")?"CONFLICT":"INVALID_INPUT");}
}
