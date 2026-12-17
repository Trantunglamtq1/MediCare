package com.medicare.identity.infrastructure;

import com.medicare.identity.application.port.out.Transactions;
import com.medicare.identity.domain.IdentityFailure;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.function.Supplier;

public final class SpringTransactions implements Transactions {
    private final TransactionTemplate template;
    public SpringTransactions(TransactionTemplate template) { this.template=template; }
    @Override public <T>T required(Supplier<T> work) {
        try { return template.execute(status->work.get()); }
        catch(DataIntegrityViolationException ex) {
            // Concurrent duplicate emails have the same contract as an already visible account.
            if(ex.getMostSpecificCause().getMessage()!=null && ex.getMostSpecificCause().getMessage().contains("users.email"))
                throw new IdentityFailure("EMAIL_CONFLICT");
            throw ex;
        }
    }
}
