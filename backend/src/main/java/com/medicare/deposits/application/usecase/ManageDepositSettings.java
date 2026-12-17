package com.medicare.deposits.application.usecase;

import com.medicare.deposits.application.port.out.DepositSettingsRepository;
import com.medicare.deposits.domain.DepositActor;
import com.medicare.deposits.domain.DepositFailure;
import com.medicare.deposits.domain.DepositSettings;

public final class ManageDepositSettings {
    private final DepositSettingsRepository repository;

    public ManageDepositSettings(DepositSettingsRepository repository) {
        this.repository = repository;
    }

    public DepositSettings getForAuthenticated(DepositActor actor) {
        if (actor == null || actor.id() <= 0 || actor.roles().isEmpty()) {
            throw new DepositFailure("FORBIDDEN");
        }
        return repository.get();
    }

    public DepositSettings update(
            DepositActor actor,
            long defaultAmountMinor,
            int expiryMinutes,
            String bankBin,
            String bankName,
            String accountNumber,
            String accountHolder,
            long nowEpochSeconds
    ) {
        if (actor == null || !actor.isAdmin()) {
            throw new DepositFailure("FORBIDDEN");
        }
        DepositSettings validated = DepositSettings.validated(
                defaultAmountMinor,
                expiryMinutes,
                bankBin,
                bankName,
                accountNumber,
                accountHolder,
                nowEpochSeconds
        );
        return repository.save(validated, actor.id());
    }
}
