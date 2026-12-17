package com.medicare.patients.application.usecase;
import com.medicare.patients.application.model.*;
import com.medicare.patients.application.port.out.*;
import com.medicare.patients.domain.*;
import com.medicare.identity.domain.AdminActor;
public final class ListPatientAccounts{
 private final PatientAccountRepository repo;private final PatientTransactions tx;
 public ListPatientAccounts(PatientAccountRepository repo,PatientTransactions tx){this.repo=repo;this.tx=tx;}
 public PatientAccountPage execute(AdminActor actor,int page,int size,String query,String status){
  PatientAccountRules.admin(actor);String q=query==null?"":query.trim();
  if(page<0 || page>1000000 || size<1 || size>100 || q.length()>100 || q.codePoints().anyMatch(Character::isISOControl))throw new PatientAccountFailure("INVALID_INPUT");
  if(status!=null)PatientAccountRules.status(status);
  return tx.required(()->repo.list(page,size,q,status));
 }
}
