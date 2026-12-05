package com.medicare.bootstrap;
import com.medicare.doctors.application.port.out.*;
import com.medicare.doctors.application.usecase.*;
import com.medicare.doctors.infrastructure.SpringDoctorTransactions;
import com.medicare.identity.application.port.in.AccountAdministration;
import com.medicare.identity.application.port.out.PasswordHasher;
import org.springframework.context.annotation.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Clock;
@Configuration(proxyBeanMethods=false)
public class DoctorConfiguration {
 @Bean DoctorTransactions doctorTransactions(PlatformTransactionManager manager){return new SpringDoctorTransactions(new TransactionTemplate(manager));}
 @Bean ListDoctors listDoctors(DoctorRepository repo,DoctorTransactions tx){return new ListDoctors(repo,tx);}
 @Bean GetDoctor getDoctor(DoctorRepository repo,DoctorTransactions tx){return new GetDoctor(repo,tx);}
 @Bean CreateDoctor createDoctor(DoctorRepository repo,DoctorTransactions tx,DoctorAudit audit,AccountAdministration accounts,PasswordHasher passwords,Clock clock){return new CreateDoctor(repo,tx,audit,accounts,passwords,clock);}
 @Bean UpdateDoctor updateDoctor(DoctorRepository repo,DoctorTransactions tx,DoctorAudit audit,AccountAdministration accounts){return new UpdateDoctor(repo,tx,audit,accounts);}
 @Bean SetDoctorStatus setDoctorStatus(DoctorRepository repo,DoctorTransactions tx,DoctorAudit audit,AccountAdministration accounts,Clock clock){return new SetDoctorStatus(repo,tx,audit,accounts,clock);}
}
