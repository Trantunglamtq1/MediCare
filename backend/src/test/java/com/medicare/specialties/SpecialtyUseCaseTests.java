package com.medicare.specialties;
import com.medicare.specialties.domain.*;
import com.medicare.specialties.application.port.out.*;
import com.medicare.specialties.application.usecase.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.function.Supplier;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
class SpecialtyUseCaseTests {
 final SpecialtyRepository repo=mock(SpecialtyRepository.class);
 final SpecialtyAudit audit=mock(SpecialtyAudit.class);
 final SpecialtyTransactions tx=new SpecialtyTransactions(){public <T>T required(Supplier<T> w){return w.get();}};
 final AdminActor admin=new AdminActor(1,Set.of("admin"));
 @Test void normalizesAndCreatesWithAudit() {
  when(repo.create("CARD","Cardiology")).thenReturn(new Specialty(2,"CARD","Cardiology"));
  assertThat(new CreateSpecialty(repo,tx,audit).execute(admin," card "," Cardiology ").code()).isEqualTo("CARD");
  verify(audit).append(1,"SPECIALTY_CREATED",2);
 }
 @Test void deniesNonAdminForAllUseCasesBeforeStorage() {
  var actor=new AdminActor(2,Set.of("doctor"));
  assertThatThrownBy(()->new ListSpecialties(repo,tx).execute(actor,0,20)).hasMessage("FORBIDDEN");
  assertThatThrownBy(()->new CreateSpecialty(repo,tx,audit).execute(actor,"A","A")).hasMessage("FORBIDDEN");
  assertThatThrownBy(()->new UpdateSpecialty(repo,tx,audit).execute(actor,1,"A",null)).hasMessage("FORBIDDEN");
  assertThatThrownBy(()->new DeleteSpecialty(repo,tx,audit).execute(actor,1)).hasMessage("FORBIDDEN");
  verifyNoInteractions(repo,audit);
 }
 @Test void validationAndPaginationAreBounded() {
  for(String code:List.of("","1BAD","A B","A".repeat(33))) assertThatThrownBy(()->Specialty.validCode(code)).hasMessage("INVALID_INPUT");
  for(String name:List.of(" ","A".repeat(121),"A\nB")) assertThatThrownBy(()->Specialty.validName(name)).hasMessage("INVALID_INPUT");
  assertThatThrownBy(()->new ListSpecialties(repo,tx).execute(admin,-1,20)).hasMessage("INVALID_INPUT");
  assertThatThrownBy(()->new ListSpecialties(repo,tx).execute(admin,0,101)).hasMessage("INVALID_INPUT");
 }
 @Test void patchPreservesOmittedAndRejectsDuplicateAndMissing() {
  when(repo.find(2)).thenReturn(Optional.of(new Specialty(2,"OLD","Name")));
  when(repo.update(any())).thenAnswer(i->i.getArgument(0));
  assertThat(new UpdateSpecialty(repo,tx,audit).execute(admin,2,null,"New")).isEqualTo(new Specialty(2,"OLD","New"));
  when(repo.codeExists("NEW",2)).thenReturn(true);
  assertThatThrownBy(()->new UpdateSpecialty(repo,tx,audit).execute(admin,2,"new",null)).hasMessage("SPECIALTY_CODE_CONFLICT");
  assertThatThrownBy(()->new UpdateSpecialty(repo,tx,audit).execute(admin,3,"new",null)).hasMessage("SPECIALTY_NOT_FOUND");
 }
 @Test void referencePreventsDeletionAndAudit() {
  when(repo.find(2)).thenReturn(Optional.of(new Specialty(2,"A","Name")));when(repo.referenced(2)).thenReturn(true);
  assertThatThrownBy(()->new DeleteSpecialty(repo,tx,audit).execute(admin,2)).hasMessage("SPECIALTY_IN_USE");
  verify(repo,never()).delete(anyLong());verifyNoInteractions(audit);
 }
}
