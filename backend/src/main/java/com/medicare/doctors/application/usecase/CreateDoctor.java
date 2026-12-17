package com.medicare.doctors.application.usecase;
import com.medicare.doctors.application.model.*;
import com.medicare.doctors.application.port.out.*;
import com.medicare.doctors.domain.*;
import com.medicare.identity.domain.AdminActor;
import com.medicare.identity.application.port.in.AccountAdministration;
import com.medicare.identity.application.port.out.PasswordHasher;
import java.time.Clock;
public final class CreateDoctor{
 private final DoctorRepository repo;private final DoctorTransactions tx;private final DoctorAudit audit;private final AccountAdministration accounts;private final PasswordHasher passwords;private final Clock clock;
 public CreateDoctor(DoctorRepository repo,DoctorTransactions tx,DoctorAudit audit,AccountAdministration accounts,PasswordHasher passwords,Clock clock){this.repo=repo;this.tx=tx;this.audit=audit;this.accounts=accounts;this.passwords=passwords;this.clock=clock;}
 public DoctorView execute(AdminActor actor,DoctorDraft draft){
  DoctorRules.admin(actor);String hash=passwords.hash(draft.password());
  return tx.required(()->{
   repo.validateReferences(draft.specialtyIds(),draft.clinicIds());
   if(repo.licenseExists(draft.licenseNumber(),0))throw new DoctorFailure("LICENSE_CONFLICT");
   long userId=accounts.createDoctor(draft.email(),draft.fullName(),hash,draft.phone(),clock.instant().getEpochSecond());
   long id=repo.create(userId,draft);audit.append(actor.id(),"DOCTOR_CREATED",id);
   return repo.find(id).orElseThrow();
  });
 }
}
