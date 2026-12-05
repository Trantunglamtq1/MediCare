package com.medicare.specialties.application.usecase;
import com.medicare.specialties.domain.*;
import com.medicare.specialties.application.port.out.*;
public final class DeleteSpecialty {
 private final SpecialtyRepository repository; private final SpecialtyTransactions transactions; private final SpecialtyAudit audit;
 public DeleteSpecialty(SpecialtyRepository repository,SpecialtyTransactions transactions,SpecialtyAudit audit) {
  this.repository=repository;this.transactions=transactions;this.audit=audit;
 }
 public void execute(AdminActor actor,long id) {
 actor.requireAdmin();Specialty.validId(id);
 transactions.required(()->{
  repository.find(id).orElseThrow(()->new SpecialtyFailure("SPECIALTY_NOT_FOUND"));
  if(repository.referenced(id)) throw new SpecialtyFailure("SPECIALTY_IN_USE");
  repository.delete(id);audit.append(actor.id(),"SPECIALTY_DELETED",id);return null;
 });
}
}
