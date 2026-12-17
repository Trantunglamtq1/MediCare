package com.medicare.doctors.application.usecase;
import com.medicare.doctors.application.model.*;
import com.medicare.doctors.application.port.out.*;
import com.medicare.doctors.domain.*;
import com.medicare.identity.domain.AdminActor;
import com.medicare.identity.application.port.in.AccountAdministration;
public final class UpdateDoctor{
 private final DoctorRepository repo;private final DoctorTransactions tx;private final DoctorAudit audit;private final AccountAdministration accounts;
 public UpdateDoctor(DoctorRepository repo,DoctorTransactions tx,DoctorAudit audit,AccountAdministration accounts){this.repo=repo;this.tx=tx;this.audit=audit;this.accounts=accounts;}
 public DoctorView execute(AdminActor actor,long id,DoctorPatch patch){
  DoctorRules.admin(actor);DoctorRules.id(id);
  return tx.required(()->{
   DoctorView old=repo.find(id).orElseThrow(()->new DoctorFailure("DOCTOR_NOT_FOUND"));
   if(patch.has("specialtyIds") || patch.has("clinicIds"))repo.validateReferences(patch.has("specialtyIds")?patch.specialtyIds():null,patch.has("clinicIds")?patch.clinicIds():null);
   String license=patch.has("licenseNumber")?patch.licenseNumber():old.licenseNumber();
   if(patch.has("licenseNumber") && repo.licenseExists(license,id))throw new DoctorFailure("LICENSE_CONFLICT");
   accounts.updateContact(old.userId(),patch.has("fullName")?patch.fullName():old.fullName(),patch.has("phone")?patch.phone():old.phone());
   repo.update(id,license,patch.has("biography")?patch.biography():old.biography(),patch.has("specialtyIds")?patch.specialtyIds():null,patch.has("clinicIds")?patch.clinicIds():null);
   audit.append(actor.id(),"DOCTOR_UPDATED",id);return repo.find(id).orElseThrow();
  });
 }
}
