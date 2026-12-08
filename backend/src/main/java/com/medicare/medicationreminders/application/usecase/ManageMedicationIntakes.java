package com.medicare.medicationreminders.application.usecase;

import com.medicare.medicationreminders.application.model.*;
import com.medicare.medicationreminders.application.port.out.MedicationReminderRepository;
import com.medicare.medicationreminders.domain.*;

public final class ManageMedicationIntakes {
    private final MedicationReminderRepository repository;

    public ManageMedicationIntakes(MedicationReminderRepository repository) { this.repository = repository; }

    public MedicationIntake record(MedicationReminderActor actor, long planId, long scheduledAt,
                                   String status, long now) {
        MedicationReminderRules.patient(actor);
        MedicationReminderRules.intakeStatus(status);
        if (planId <= 0 || scheduledAt <= 0 || now <= 0 || scheduledAt > now) {
            throw new MedicationReminderFailure("INVALID_INPUT");
        }
        var plan = repository.find(actor.id(), planId);
        if ("completed".equals(plan.status())) throw new MedicationReminderFailure("CONFLICT");
        if (!MedicationReminderRules.matches(plan.startsOn(), plan.endsOn(), plan.timezone(), plan.times(), scheduledAt)) {
            throw new MedicationReminderFailure("INVALID_INPUT");
        }
        return repository.recordIntake(actor.id(), planId, scheduledAt, status, now);
    }

    public MedicationIntakePage list(MedicationReminderActor actor, long planId, int page, int size) {
        MedicationReminderRules.patient(actor);
        if (planId <= 0) throw new MedicationReminderFailure("INVALID_INPUT");
        MedicationReminderRules.page(page, size);
        repository.find(actor.id(), planId);
        return repository.listIntakes(actor.id(), planId, page, size);
    }
}
