package com.medicare.bootstrap;

import com.medicare.identity.application.port.in.AccountAdministration;
import com.medicare.patients.application.port.out.*;
import com.medicare.patients.application.usecase.*;
import com.medicare.patients.infrastructure.SpringPatientTransactions;
import org.springframework.context.annotation.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Clock;

@Configuration(proxyBeanMethods = false)
public class PatientAdministrationConfiguration {
    @Bean PatientTransactions patientTransactions(PlatformTransactionManager manager) { return new SpringPatientTransactions(new TransactionTemplate(manager)); }
    @Bean ListPatientAccounts listPatientAccounts(PatientAccountRepository repo, PatientTransactions tx) { return new ListPatientAccounts(repo, tx); }
    @Bean GetPatientAccount getPatientAccount(PatientAccountRepository repo, PatientTransactions tx) { return new GetPatientAccount(repo, tx); }
    @Bean SetPatientStatus setPatientStatus(PatientAccountRepository repo, PatientTransactions tx, PatientAudit audit, AccountAdministration accounts, Clock clock) { return new SetPatientStatus(repo, tx, audit, accounts, clock); }
    @Bean GetOwnProfile getOwnProfile(OwnProfileRepository repo, PatientTransactions tx) { return new GetOwnProfile(repo, tx); }
    @Bean UpdateOwnProfile updateOwnProfile(OwnProfileRepository repo, PatientTransactions tx, OwnProfileAudit audit, AccountAdministration accounts, Clock clock) { return new UpdateOwnProfile(repo, tx, audit, accounts, clock); }
}
