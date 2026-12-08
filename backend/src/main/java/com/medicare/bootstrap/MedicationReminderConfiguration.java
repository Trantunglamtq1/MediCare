package com.medicare.bootstrap;

import com.medicare.medicationreminders.application.port.out.*;
import com.medicare.medicationreminders.application.usecase.*;
import com.medicare.medicationreminders.domain.MedicationReminderPlanFactory;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class MedicationReminderConfiguration {
    @Bean MedicationReminderPlanFactory medicationReminderPlanFactory() { return new MedicationReminderPlanFactory(); }

    @Bean ManageMedicationReminders manageMedicationReminders(MedicationReminderRepository repository,
                                                               MedicationReminderNotificationPort notifications,
                                                               MedicationReminderPlanFactory factory) {
        return new ManageMedicationReminders(repository, notifications, factory);
    }

    @Bean ManageMedicationIntakes manageMedicationIntakes(MedicationReminderRepository repository) {
        return new ManageMedicationIntakes(repository);
    }

    @Bean ProcessMedicationReminders processMedicationReminders(MedicationReminderRepository repository,
                                                                 MedicationReminderNotificationPort notifications) {
        return new ProcessMedicationReminders(repository, notifications);
    }
}
