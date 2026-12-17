package com.medicare.identity.adapter.out.persistence;
import com.medicare.identity.application.port.in.AccountAdministration;
import com.medicare.identity.application.port.out.AccountRepository;
import jakarta.persistence.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
@Repository @Transactional
public class JpaAccountAdministration implements AccountAdministration {
 @PersistenceContext private EntityManager em;
 private final AccountRepository accounts;
 public JpaAccountAdministration(AccountRepository accounts) { this.accounts=accounts; }
 public long createDoctor(String email,String name,String hash,String phone,long now) {
  long id=accounts.create(email,name,hash,"doctor",now).id();updateContact(id,name,phone);return id;
 }
 public void updateContact(long userId,String name,String phone) {
  var account=em.find(AccountEntity.class,userId);account.fullName=name;account.phone=phone;em.flush();
 }
 public void setStatus(long userId,String expectedRole,String status,long now) {
  var account=em.find(AccountEntity.class,userId);
  if(account==null || account.roles.stream().noneMatch(r->r.code.equals(expectedRole))) throw new IllegalStateException("Account role mismatch");
  account.status=status;
  if(status.equals("disabled")) em.createQuery("update SessionEntity s set s.revokedAt=:now where s.userId=:id and s.revokedAt is null")
   .setParameter("now",now).setParameter("id",userId).executeUpdate();
  em.flush();
 }
}
