package com.medicare.bootstrap;

import com.medicare.foundation.application.port.out.DatabaseProbe;
import com.medicare.foundation.application.usecase.CheckReadiness;
import com.medicare.foundation.adapter.in.health.ReadinessHealthIndicator;
import com.medicare.foundation.adapter.out.persistence.SQLiteDatabaseProbe;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import javax.sql.DataSource;

@Configuration(proxyBeanMethods = false)
public class FoundationConfiguration {
    @Bean DatabaseProbe databaseProbe(DataSource source) {
        return new SQLiteDatabaseProbe(source);
    }

    @Bean CheckReadiness checkReadiness(DatabaseProbe database) {
        return new CheckReadiness(database);
    }

    @Bean ReadinessHealthIndicator readinessHealthIndicator(CheckReadiness readiness) {
        return new ReadinessHealthIndicator(readiness);
    }
}
