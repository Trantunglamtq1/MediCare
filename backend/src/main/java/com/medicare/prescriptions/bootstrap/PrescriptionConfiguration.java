package com.medicare.prescriptions.bootstrap;
import com.medicare.prescriptions.application.port.out.PrescriptionRepository; import com.medicare.prescriptions.application.usecase.ManagePrescriptions; import org.springframework.context.annotation.*;
@Configuration(proxyBeanMethods=false) public class PrescriptionConfiguration { @Bean ManagePrescriptions managePrescriptions(PrescriptionRepository r){return new ManagePrescriptions(r);} }
