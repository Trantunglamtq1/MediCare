package com.medicare.bootstrap;
import com.medicare.discovery.application.port.out.DiscoveryRepository;
import com.medicare.discovery.application.usecase.*;
import org.springframework.context.annotation.*;
@Configuration(proxyBeanMethods = false)
public class DiscoveryConfiguration {
    @Bean ListPublicSpecialties listPublicSpecialties(DiscoveryRepository repo) { return new ListPublicSpecialties(repo); }
    @Bean ListPublicClinics listPublicClinics(DiscoveryRepository repo) { return new ListPublicClinics(repo); }
    @Bean SearchDoctors searchDoctors(DiscoveryRepository repo) { return new SearchDoctors(repo); }
    @Bean GetPublicDoctor getPublicDoctor(DiscoveryRepository repo) { return new GetPublicDoctor(repo); }
}
