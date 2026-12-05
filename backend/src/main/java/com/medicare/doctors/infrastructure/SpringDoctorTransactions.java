package com.medicare.doctors.infrastructure;
import com.medicare.doctors.application.port.out.DoctorTransactions;
import com.medicare.doctors.domain.DoctorFailure;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.function.Supplier;
public final class SpringDoctorTransactions implements DoctorTransactions {
 private final TransactionTemplate template;public SpringDoctorTransactions(TransactionTemplate template){this.template=template;}
 public <T>T required(Supplier<T> work){try{return template.execute(status->work.get());}catch(RuntimeException failure){
  for(Throwable cause=failure;cause!=null;cause=cause.getCause()){String message=cause.getMessage();if(message!=null && message.contains("UNIQUE constraint failed: users.email"))throw new DoctorFailure("EMAIL_CONFLICT");if(message!=null && message.contains("UNIQUE constraint failed: doctors.license_number"))throw new DoctorFailure("LICENSE_CONFLICT");}throw failure;
 }}
}
