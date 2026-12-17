package com.medicare.specialties.application.usecase;
import com.medicare.specialties.domain.*;
import com.medicare.specialties.application.port.out.*;
public final class UpdateSpecialty {
 private final SpecialtyRepository repository; private final SpecialtyTransactions transactions; private final SpecialtyAudit audit;
 public UpdateSpecialty(SpecialtyRepository repository,SpecialtyTransactions transactions,SpecialtyAudit audit) {
  this.repository=repository;this.transactions=transactions;this.audit=audit;
 }
 public Specialty execute(AdminActor actor,long id,String code,String name) {
 actor.requireAdmin();Specialty.validId(id);
 if(code==null && name==null) throw new SpecialtyFailure("INVALID_INPUT");
 String normalized=code==null?null:Specialty.validCode(code),label=name==null?null:Specialty.validName(name);
 return transactions.required(()->{
  Specialty current=repository.find(id).orElseThrow(()->new SpecialtyFailure("SPECIALTY_NOT_FOUND"));
  if(normalized!=null && repository.codeExists(normalized,id)) throw new SpecialtyFailure("SPECIALTY_CODE_CONFLICT");
  Specialty result=repository.update(new Specialty(id,normalized==null?current.code():normalized,label==null?current.name():label));
  audit.append(actor.id(),"SPECIALTY_UPDATED",id);return result;
 });
}
}
