package com.medicare.bootstrap;

import com.medicare.healthmetrics.application.port.out.HealthMetricRepository;
import com.medicare.healthmetrics.application.usecase.*;
import com.medicare.healthmetrics.domain.HealthMetricFactory;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class HealthMetricConfiguration {
    @Bean HealthMetricFactory healthMetricFactory() { return new HealthMetricFactory(); }
    @Bean RecordHealthMetric recordHealthMetric(HealthMetricRepository repository, HealthMetricFactory factory) {
        return new RecordHealthMetric(repository, factory);
    }
    @Bean ReadHealthMetrics readHealthMetrics(HealthMetricRepository repository) { return new ReadHealthMetrics(repository); }
    @Bean UpdateHealthMetric updateHealthMetric(HealthMetricRepository repository, HealthMetricFactory factory) {
        return new UpdateHealthMetric(repository, factory);
    }
}
