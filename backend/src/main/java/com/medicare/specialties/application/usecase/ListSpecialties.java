package com.medicare.specialties.application.usecase;
import com.medicare.specialties.domain.*;
import com.medicare.specialties.application.port.out.*;
import com.medicare.specialties.application.model.SpecialtyPage;
public final class ListSpecialties {
 private final SpecialtyRepository repository;
 private final SpecialtyTransactions transactions;
 public ListSpecialties(SpecialtyRepository repository,SpecialtyTransactions transactions) { this.repository=repository;this.transactions=transactions; }
 public SpecialtyPage execute(AdminActor actor,int page,int size) {
  actor.requireAdmin(); if(page<0 || page>1000000 || size<1 || size>100) throw new SpecialtyFailure("INVALID_INPUT");
  return transactions.required(()->repository.list(page,size));
 }
}
