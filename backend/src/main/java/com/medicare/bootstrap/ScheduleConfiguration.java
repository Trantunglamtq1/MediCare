package com.medicare.bootstrap;
import com.medicare.schedules.application.port.out.ScheduleRepository; import com.medicare.schedules.application.usecase.ManageWorkShifts; import org.springframework.context.annotation.*;
@Configuration(proxyBeanMethods=false) public class ScheduleConfiguration { @Bean ManageWorkShifts manageWorkShifts(ScheduleRepository repo){return new ManageWorkShifts(repo);} }
