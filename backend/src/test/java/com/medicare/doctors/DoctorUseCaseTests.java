package com.medicare.doctors;
import com.medicare.doctors.application.model.*;
import com.medicare.doctors.application.port.out.*;
import com.medicare.doctors.application.usecase.*;
import com.medicare.identity.domain.AdminActor;
import com.medicare.identity.application.port.in.AccountAdministration;
import com.medicare.identity.application.port.out.PasswordHasher;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.time.*;
import java.util.function.Supplier;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
class DoctorUseCaseTests {
 final DoctorRepository repo=mock(DoctorRepository.class);final DoctorAudit audit=mock(DoctorAudit.class);
 final AccountAdministration accounts=mock(AccountAdministration.class);final PasswordHasher passwords=mock(PasswordHasher.class);
 final DoctorTransactions tx=new DoctorTransactions(){public <T>T required(Supplier<T> work){return work.get();}};
 final Clock clock=Clock.fixed(Instant.ofEpochSecond(1800000000),ZoneOffset.UTC);
 final AdminActor admin=new AdminActor(1,Set.of("admin"));
 DoctorDraft draft(){return new DoctorDraft(" Doctor@Example.com "," Doctor ","Synthetic-password-123",null," lic-1 ",null,List.of(1L),List.of(1L));}
 DoctorView view(){return new DoctorView(1,2,"doctor@example.com","Doctor",null,"active","LIC-1",null,List.of(1L),List.of(1L));}
 @Test void draftValidatesAndRedacts(){assertThat(draft().email()).isEqualTo("doctor@example.com");assertThat(draft().licenseNumber()).isEqualTo("LIC-1");assertThat(draft().toString()).doesNotContain("Synthetic");assertThatThrownBy(()->new DoctorDraft("d@example.com","D","Synthetic-password-123",null,"L",null,List.of(),List.of(1L))).hasMessage("INVALID_INPUT");}
 @Test void allUseCasesDenyWrongRole(){var actor=new AdminActor(3,Set.of("patient"));
  assertThatThrownBy(()->new ListDoctors(repo,tx).execute(actor,0,20,null,null,null)).hasMessage("FORBIDDEN");
  assertThatThrownBy(()->new GetDoctor(repo,tx).execute(actor,1)).hasMessage("FORBIDDEN");
  assertThatThrownBy(()->new CreateDoctor(repo,tx,audit,accounts,passwords,clock).execute(actor,draft())).hasMessage("FORBIDDEN");
  assertThatThrownBy(()->new UpdateDoctor(repo,tx,audit,accounts).execute(actor,1,new DoctorPatch(Set.of("phone"),null,null,null,null,null,null))).hasMessage("FORBIDDEN");
  assertThatThrownBy(()->new SetDoctorStatus(repo,tx,audit,accounts,clock).execute(actor,1,"disabled")).hasMessage("FORBIDDEN");verifyNoInteractions(repo,accounts,audit,passwords);
 }
 @Test void createUsesFixedDoctorBoundaryAndAudits(){when(passwords.hash(anyString())).thenReturn("hash");when(accounts.createDoctor(anyString(),anyString(),anyString(),isNull(),anyLong())).thenReturn(2L);when(repo.create(eq(2L),any())).thenReturn(1L);when(repo.find(1)).thenReturn(Optional.of(view()));assertThat(new CreateDoctor(repo,tx,audit,accounts,passwords,clock).execute(admin,draft()).userId()).isEqualTo(2);verify(repo).validateReferences(List.of(1L),List.of(1L));verify(audit).append(1,"DOCTOR_CREATED",1);}
 @Test void statusUsesRoleAndRevocationBoundary(){when(repo.find(1)).thenReturn(Optional.of(view()));new SetDoctorStatus(repo,tx,audit,accounts,clock).execute(admin,1,"disabled");verify(accounts).setStatus(2,"doctor","disabled",1800000000);verify(repo).setActive(1,false);}
 @Test void listAndPatchRejectInvalidValues(){assertThatThrownBy(()->new ListDoctors(repo,tx).execute(admin,0,101,null,null,null)).hasMessage("INVALID_INPUT");assertThatThrownBy(()->new DoctorPatch(Set.of("role"),null,null,null,null,null,null)).hasMessage("INVALID_INPUT");assertThatThrownBy(()->new DoctorPatch(Set.of("clinicIds"),null,null,null,null,null,List.of(1L,1L))).hasMessage("INVALID_INPUT");}
}
