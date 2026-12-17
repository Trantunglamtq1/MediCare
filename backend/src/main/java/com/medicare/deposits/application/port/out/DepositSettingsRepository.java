package com.medicare.deposits.application.port.out;

import com.medicare.deposits.domain.DepositSettings;

public interface DepositSettingsRepository {
    DepositSettings get();
    DepositSettings save(DepositSettings settings, long actorUserId);
}
