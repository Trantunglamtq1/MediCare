package com.medicare.deposits.infrastructure;

import com.medicare.deposits.application.port.out.DepositRepository;
import com.medicare.deposits.application.port.out.DepositSettingsRepository;
import com.medicare.deposits.application.port.out.QrPayloadGenerator;
import com.medicare.deposits.application.usecase.ManageAdminDeposits;
import com.medicare.deposits.application.usecase.ManageDepositSettings;
import com.medicare.deposits.application.usecase.ManagePatientDeposits;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class DepositModuleConfiguration {
    @Bean
    ManagePatientDeposits managePatientDeposits(
            DepositRepository deposits,
            DepositSettingsRepository settings,
            QrPayloadGenerator qrGenerator
    ) {
        return new ManagePatientDeposits(deposits, settings, qrGenerator);
    }

    @Bean
    ManageAdminDeposits manageAdminDeposits(DepositRepository deposits) {
        return new ManageAdminDeposits(deposits);
    }

    @Bean
    ManageDepositSettings manageDepositSettings(DepositSettingsRepository settings) {
        return new ManageDepositSettings(settings);
    }
}
