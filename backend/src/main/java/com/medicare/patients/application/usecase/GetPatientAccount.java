package com.medicare.patients.application.usecase;
import com.medicare.patients.application.model.*;
import com.medicare.patients.application.port.out.*;
import com.medicare.patients.domain.*;
import com.medicare.identity.domain.AdminActor;
public final class GetPatientAccount{
 private final PatientAccountRepository repo;private final PatientTransactions tx;
 public GetPatientAccount(PatientAccountRepository repo,PatientTransactions tx){this.repo=repo;this.tx=tx;}
 public PatientAccountView execute(AdminActor actor,long id){PatientAccountRules.admin(actor);PatientAccountRules.id(id);return tx.required(()->repo.find(id).orElseThrow(()->new PatientAccountFailure("PATIENT_ACCOUNT_NOT_FOUND")));}
}
