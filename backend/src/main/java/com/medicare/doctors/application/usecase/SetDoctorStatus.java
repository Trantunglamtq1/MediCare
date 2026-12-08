package com.medicare.doctors.application.usecase;
import com.medicare.doctors.application.model.*;
import com.medicare.doctors.application.port.out.*;
import com.medicare.doctors.domain.*;
import com.medicare.identity.domain.AdminActor;
import com.medicare.identity.application.port.in.AccountAdministration;
import java.time.Clock;
public final class SetDoctorStatus{
 private final DoctorRepository repo;private final DoctorTransactions tx;private final DoctorAudit audit;private final AccountAdministration accounts;private final Clock clock;
 public SetDoctorStatus(DoctorRepository repo,DoctorTransactions tx,DoctorAudit audit,AccountAdministration accounts,Clock clock){this.repo=repo;this.tx=tx;this.audit=audit;this.accounts=accounts;this.clock=clock;}
 public DoctorView execute(AdminActor actor,long id,String status){
  DoctorRules.admin(actor);DoctorRules.id(id);DoctorRules.status(status);
  return tx.required(()->{
   var doctor=repo.find(id).orElseThrow(()->new DoctorFailure("DOCTOR_NOT_FOUND"));
   accounts.setStatus(doctor.userId(),"doctor",status,clock.instant().getEpochSecond());repo.setActive(id,status.equals("active"));
   audit.append(actor.id(),"DOCTOR_STATUS_CHANGED",id);return repo.find(id).orElseThrow();
  });
 }
}
