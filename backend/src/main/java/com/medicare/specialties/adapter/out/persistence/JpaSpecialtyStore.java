package com.medicare.specialties.adapter.out.persistence;
import com.medicare.specialties.domain.Specialty;
import com.medicare.specialties.application.model.SpecialtyPage;
import com.medicare.specialties.application.port.out.*;
import jakarta.persistence.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.util.Optional;
@Repository @Transactional(readOnly=true)
public class JpaSpecialtyStore implements SpecialtyRepository,SpecialtyAudit {
 @PersistenceContext private EntityManager em;
 private final Clock clock;
 public JpaSpecialtyStore(Clock clock) { this.clock=clock; }
 public SpecialtyPage list(int page,int size) {
  long total=em.createQuery("select count(s) from SpecialtyEntity s",Long.class).getSingleResult();
  var items=em.createQuery("select s from SpecialtyEntity s order by s.id",SpecialtyEntity.class)
   .setFirstResult(page*size).setMaxResults(size).getResultList().stream().map(this::model).toList();
  return new SpecialtyPage(items,page,size,total);
 }
 public Optional<Specialty> find(long id) { return Optional.ofNullable(em.find(SpecialtyEntity.class,id)).map(this::model); }
 public boolean codeExists(String code,long excludingId) {
  return em.createQuery("select count(s) from SpecialtyEntity s where upper(trim(s.code))=:code and s.id<>:id",Long.class)
   .setParameter("code",code).setParameter("id",excludingId).getSingleResult()>0;
 }
 @Transactional public Specialty create(String code,String name) {
  var entity=new SpecialtyEntity();entity.code=code;entity.name=name;em.persist(entity);em.flush();return model(entity);
 }
 @Transactional public Specialty update(Specialty specialty) {
  var entity=em.find(SpecialtyEntity.class,specialty.id());entity.code=specialty.code();entity.name=specialty.name();em.flush();return model(entity);
 }
 public boolean referenced(long id) {
  return ((Number)em.createNativeQuery("select count(*) from doctor_specialties where specialty_id=?1").setParameter(1,id).getSingleResult()).longValue()>0;
 }
 @Transactional public void delete(long id) { em.remove(em.find(SpecialtyEntity.class,id));em.flush(); }
 @Transactional public void append(long actor,String action,long specialtyId) {
  em.createNativeQuery("insert into audit_logs(actor_user_id,action,entity_type,entity_key,summary,created_at) values(?1,?2,'specialty',?3,'Specialty catalog mutation',?4)")
   .setParameter(1,actor).setParameter(2,action).setParameter(3,Long.toString(specialtyId)).setParameter(4,clock.instant().getEpochSecond()).executeUpdate();
 }
 private Specialty model(SpecialtyEntity entity) { return new Specialty(entity.id,entity.code,entity.name); }
}
