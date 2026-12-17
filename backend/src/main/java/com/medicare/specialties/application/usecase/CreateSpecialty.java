package com.medicare.specialties.application.usecase;
import com.medicare.specialties.domain.*;
import com.medicare.specialties.application.port.out.*;
public final class CreateSpecialty {
 private final SpecialtyRepository repository; private final SpecialtyTransactions transactions; private final SpecialtyAudit audit;
 public CreateSpecialty(SpecialtyRepository repository,SpecialtyTransactions transactions,SpecialtyAudit audit) {
  this.repository=repository;this.transactions=transactions;this.audit=audit;
 }
 public Specialty execute(AdminActor actor,String code,String name) {
 actor.requireAdmin();String normalized=Specialty.validCode(code), label=Specialty.validName(name);
 return transactions.required(()->{
  if(repository.codeExists(normalized,0)) throw new SpecialtyFailure("SPECIALTY_CODE_CONFLICT");
  Specialty result=repository.create(normalized,label);audit.append(actor.id(),"SPECIALTY_CREATED",result.id());return result;
 });
}
}
