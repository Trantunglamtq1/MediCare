package com.medicare.bootstrap;

import com.medicare.visits.application.port.out.VisitRepository;
import com.medicare.visits.application.usecase.VisitHistory;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class VisitConfiguration {
    @Bean VisitHistory visitHistory(VisitRepository repository) { return new VisitHistory(repository); }
}
