package com.medicare.specialties.infrastructure;
import com.medicare.specialties.application.port.out.SpecialtyTransactions;
import com.medicare.specialties.domain.SpecialtyFailure;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.function.Supplier;
public final class SpringSpecialtyTransactions implements SpecialtyTransactions {
 private final TransactionTemplate template;
 public SpringSpecialtyTransactions(TransactionTemplate template) { this.template=template; }
 public <T>T required(Supplier<T> work) {
  try { return template.execute(status->work.get()); }
  catch(RuntimeException failure) {
   for(Throwable cause=failure;cause!=null;cause=cause.getCause()) {
    String message=cause.getMessage();
    if(message!=null && message.contains("UNIQUE constraint failed: specialties.code")) throw new SpecialtyFailure("SPECIALTY_CODE_CONFLICT");
    if(message!=null && message.contains("FOREIGN KEY constraint failed")) throw new SpecialtyFailure("SPECIALTY_IN_USE");
   }
   throw failure;
  }
 }
}
