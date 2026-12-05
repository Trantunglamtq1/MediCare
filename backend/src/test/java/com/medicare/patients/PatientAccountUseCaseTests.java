package com.medicare.patients;
import com.medicare.patients.application.port.out.*;
import com.medicare.patients.application.model.*;
import com.medicare.patients.application.usecase.*;
import com.medicare.identity.domain.AdminActor;
import com.medicare.identity.application.port.in.AccountAdministration;
import org.junit.jupiter.api.Test;
import java.util.*;import java.time.*;import java.util.function.Supplier;
import static org.mockito.Mockito.*;import static org.assertj.core.api.Assertions.*;
class PatientAccountUseCaseTests {
 final PatientAccountRepository repo=mock(PatientAccountRepository.class);final PatientAudit audit=mock(PatientAudit.class);final AccountAdministration accounts=mock(AccountAdministration.class);
 final PatientTransactions tx=new PatientTransactions(){public <T>T required(Supplier<T> work){return work.get();}};
 final AdminActor admin=new AdminActor(1,Set.of("admin"));final Clock clock=Clock.fixed(Instant.ofEpochSecond(1800000000),ZoneOffset.UTC);
 @Test void threeUseCasesCheckAdminBeforeRepository(){var patient=new AdminActor(2,Set.of("patient"));assertThatThrownBy(()->new ListPatientAccounts(repo,tx).execute(patient,0,20,null,null)).hasMessage("FORBIDDEN");assertThatThrownBy(()->new GetPatientAccount(repo,tx).execute(patient,2)).hasMessage("FORBIDDEN");assertThatThrownBy(()->new SetPatientStatus(repo,tx,audit,accounts,clock).execute(patient,2,"disabled")).hasMessage("FORBIDDEN");verifyNoInteractions(repo,audit,accounts);}
 @Test void pagingStatusAndIdInvalidAreRejected(){assertThatThrownBy(()->new ListPatientAccounts(repo,tx).execute(admin,0,101,null,null)).hasMessage("INVALID_INPUT");assertThatThrownBy(()->new GetPatientAccount(repo,tx).execute(admin,0)).hasMessage("INVALID_INPUT");assertThatThrownBy(()->new SetPatientStatus(repo,tx,audit,accounts,clock).execute(admin,2,"locked")).hasMessage("INVALID_INPUT");}
 @Test void missingOrOutOfScopeDoesNotMutateIdentity(){assertThatThrownBy(()->new SetPatientStatus(repo,tx,audit,accounts,clock).execute(admin,2,"disabled")).hasMessage("PATIENT_ACCOUNT_NOT_FOUND");verifyNoInteractions(accounts,audit);}
 @Test void statusCallsPublicIdentityBoundaryAndAudits(){when(repo.find(2)).thenReturn(Optional.of(new PatientAccountView(2,"p@example.com","Patient",null,"active",null,null)));new SetPatientStatus(repo,tx,audit,accounts,clock).execute(admin,2,"disabled");verify(accounts).setStatus(2,"patient","disabled",1800000000);verify(audit).append(1,2);}
}
