package com.medicare.bootstrap;
import com.medicare.specialties.application.port.out.*;
import com.medicare.specialties.application.usecase.*;
import com.medicare.specialties.infrastructure.SpringSpecialtyTransactions;
import org.springframework.context.annotation.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
@Configuration(proxyBeanMethods=false)
public class SpecialtyConfiguration {
 @Bean SpecialtyTransactions specialtyTransactions(PlatformTransactionManager manager) { return new SpringSpecialtyTransactions(new TransactionTemplate(manager)); }
 @Bean ListSpecialties listSpecialties(SpecialtyRepository repository,SpecialtyTransactions tx) { return new ListSpecialties(repository,tx); }
 @Bean CreateSpecialty createSpecialty(SpecialtyRepository repository,SpecialtyTransactions tx,SpecialtyAudit audit) { return new CreateSpecialty(repository,tx,audit); }
 @Bean UpdateSpecialty updateSpecialty(SpecialtyRepository repository,SpecialtyTransactions tx,SpecialtyAudit audit) { return new UpdateSpecialty(repository,tx,audit); }
 @Bean DeleteSpecialty deleteSpecialty(SpecialtyRepository repository,SpecialtyTransactions tx,SpecialtyAudit audit) { return new DeleteSpecialty(repository,tx,audit); }
}
