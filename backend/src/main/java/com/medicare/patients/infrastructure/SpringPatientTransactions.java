package com.medicare.patients.infrastructure;

import com.medicare.patients.application.port.out.PatientTransactions;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.function.Supplier;

public final class SpringPatientTransactions implements PatientTransactions {
    private final TransactionTemplate template;
    public SpringPatientTransactions(TransactionTemplate template) { this.template = template; }
    @Override public <T> T required(Supplier<T> work) { return template.execute(status -> work.get()); }
}
