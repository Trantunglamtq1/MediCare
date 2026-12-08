package com.medicare.bootstrap;

import com.medicare.reminders.application.port.out.AppointmentReminderRepository;
import com.medicare.reminders.application.port.out.ReminderNotificationPort;
import com.medicare.reminders.application.usecase.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AppointmentReminderConfiguration {
    @Bean
    ManageAppointmentReminderSettings manageAppointmentReminderSettings(AppointmentReminderRepository repository,
                                                                        ReminderNotificationPort notifications) {
        return new ManageAppointmentReminderSettings(repository, notifications);
    }

    @Bean
    ListAppointmentReminders listAppointmentReminders(AppointmentReminderRepository repository,
                                                      ReminderNotificationPort notifications) {
        return new ListAppointmentReminders(repository, notifications);
    }

    @Bean
    ProcessAppointmentReminders processAppointmentReminders(AppointmentReminderRepository repository,
                                                            ReminderNotificationPort notifications) {
        return new ProcessAppointmentReminders(repository, notifications);
    }
}
