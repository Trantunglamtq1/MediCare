package com.medicare.bootstrap;

import com.medicare.followup.application.port.out.FollowUpRepository;
import com.medicare.followup.application.usecase.ManageFollowUps;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class FollowUpConfiguration {
    @Bean ManageFollowUps manageFollowUps(FollowUpRepository repository) {
        return new ManageFollowUps(repository);
    }
}
