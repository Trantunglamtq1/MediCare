package com.medicare.patients.application.usecase;
import com.medicare.patients.application.model.*;
import com.medicare.patients.application.port.out.*;
import com.medicare.patients.domain.*;
import com.medicare.identity.domain.AdminActor;
import com.medicare.identity.application.port.in.AccountAdministration;
import java.time.Clock;
public final class SetPatientStatus{
 private final PatientAccountRepository repo;private final PatientTransactions tx;private final PatientAudit audit;private final AccountAdministration accounts;private final Clock clock;
 public SetPatientStatus(PatientAccountRepository repo,PatientTransactions tx,PatientAudit audit,AccountAdministration accounts,Clock clock){this.repo=repo;this.tx=tx;this.audit=audit;this.accounts=accounts;this.clock=clock;}
 public PatientAccountView execute(AdminActor actor,long id,String status){PatientAccountRules.admin(actor);PatientAccountRules.id(id);PatientAccountRules.status(status);
  return tx.required(()->{repo.find(id).orElseThrow(()->new PatientAccountFailure("PATIENT_ACCOUNT_NOT_FOUND"));accounts.setStatus(id,"patient",status,clock.instant().getEpochSecond());audit.append(actor.id(),id);return repo.find(id).orElseThrow();});
 }
}
