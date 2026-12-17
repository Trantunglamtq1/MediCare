package com.medicare.doctors.adapter.out.persistence;
import com.medicare.doctors.application.model.*;
import com.medicare.doctors.application.port.out.*;
import com.medicare.doctors.domain.DoctorFailure;
import jakarta.persistence.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.util.*;
@Repository @Transactional(readOnly=true)
public class JpaDoctorStore implements DoctorRepository,DoctorAudit {
 @PersistenceContext private EntityManager em;private final Clock clock;
 public JpaDoctorStore(Clock clock){this.clock=clock;}
 private static final String FROM=" from doctors d join users u on u.id=d.user_id ";
 private static final String SELECT="select d.id,d.user_id,u.email,u.full_name,u.phone,u.status,d.license_number,d.biography";
 public DoctorPage list(int page,int size,String query,String status,Long specialtyId){
  String where=" where (instr(lower(u.full_name),:q)>0 or instr(lower(u.email),:q)>0 or instr(lower(d.license_number),:q)>0)";
  if(status!=null)where+=" and u.status=:status";
  if(specialtyId!=null)where+=" and exists(select 1 from doctor_specialties ds where ds.doctor_id=d.id and ds.specialty_id=:specialty)";
  Query count=em.createNativeQuery("select count(*)"+FROM+where),rows=em.createNativeQuery(SELECT+FROM+where+" order by d.id");
  for(Query request:List.of(count,rows)){request.setParameter("q",query.toLowerCase(Locale.ROOT));if(status!=null)request.setParameter("status",status);if(specialtyId!=null)request.setParameter("specialty",specialtyId);}
  long total=((Number)count.getSingleResult()).longValue();
  List<?> raw=rows.setFirstResult(page*size).setMaxResults(size).getResultList();
  return new DoctorPage(raw.stream().map(row->view((Object[])row)).toList(),page,size,total);
 }
 public Optional<DoctorView> find(long id){List<?> rows=em.createNativeQuery(SELECT+FROM+" where d.id=?1").setParameter(1,id).getResultList();return rows.isEmpty()?Optional.empty():Optional.of(view((Object[])rows.getFirst()));}
 private DoctorView view(Object[] row){long id=((Number)row[0]).longValue();return new DoctorView(id,((Number)row[1]).longValue(),(String)row[2],(String)row[3],(String)row[4],(String)row[5],(String)row[6],(String)row[7],ids("select specialty_id from doctor_specialties where doctor_id=?1 order by specialty_id",id),ids("select clinic_id from doctor_clinics where doctor_id=?1 and is_active=1 order by clinic_id",id));}
 private List<Long> ids(String sql,long id){return ((List<?>)em.createNativeQuery(sql).setParameter(1,id).getResultList()).stream().map(v->((Number)v).longValue()).toList();}
 public boolean licenseExists(String license,long exceptId){return ((Number)em.createNativeQuery("select count(*) from doctors where upper(trim(license_number))=?1 and id<>?2").setParameter(1,license).setParameter(2,exceptId).getSingleResult()).longValue()>0;}
 public void validateReferences(List<Long> specialties,List<Long> clinics){
  if(specialties!=null && ((Number)em.createNativeQuery("select count(*) from specialties where id in (:ids)").setParameter("ids",specialties).getSingleResult()).intValue()!=specialties.size())throw new DoctorFailure("INVALID_REFERENCE");
  if(clinics!=null && ((Number)em.createNativeQuery("select count(*) from clinics where id in (:ids) and is_active=1").setParameter("ids",clinics).getSingleResult()).intValue()!=clinics.size())throw new DoctorFailure("INVALID_REFERENCE");
 }
 @Transactional public long create(long userId,DoctorDraft draft){var doctor=new DoctorEntity();doctor.userId=userId;doctor.license=draft.licenseNumber();doctor.biography=draft.biography();em.persist(doctor);em.flush();selections(doctor.id,draft.specialtyIds(),draft.clinicIds());return doctor.id;}
 @Transactional public void update(long id,String license,String biography,List<Long> specialties,List<Long> clinics){var doctor=em.find(DoctorEntity.class,id);doctor.license=license;doctor.biography=biography;em.flush();selections(id,specialties,clinics);}
 private void selections(long id,List<Long> specialties,List<Long> clinics){
  if(specialties!=null){em.createNativeQuery("delete from doctor_specialties where doctor_id=?1").setParameter(1,id).executeUpdate();for(long specialty:specialties)em.createNativeQuery("insert into doctor_specialties(doctor_id,specialty_id) values(?1,?2)").setParameter(1,id).setParameter(2,specialty).executeUpdate();}
  if(clinics!=null){em.createQuery("update DoctorAssignmentEntity a set a.active=0 where a.doctorId=:id").setParameter("id",id).executeUpdate();
   for(long clinic:clinics)em.createNativeQuery("insert into doctor_clinics(doctor_id,clinic_id,is_active) values(?1,?2,1) on conflict(doctor_id,clinic_id) do update set is_active=1").setParameter(1,id).setParameter(2,clinic).executeUpdate();}
 }
 @Transactional public void setActive(long id,boolean active){var doctor=em.find(DoctorEntity.class,id);doctor.active=active?1:0;em.flush();}
 @Transactional public void append(long actor,String action,long id){em.createNativeQuery("insert into audit_logs(actor_user_id,action,entity_type,entity_key,summary,created_at) values(?1,?2,'doctor',?3,'Doctor administration event',?4)").setParameter(1,actor).setParameter(2,action).setParameter(3,Long.toString(id)).setParameter(4,clock.instant().getEpochSecond()).executeUpdate();}
}
