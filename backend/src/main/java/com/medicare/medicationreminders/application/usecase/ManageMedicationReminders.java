package com.medicare.medicationreminders.application.usecase;

import com.medicare.medicationreminders.application.model.*;
import com.medicare.medicationreminders.application.port.out.*;
import com.medicare.medicationreminders.domain.*;

public final class ManageMedicationReminders {
    private final MedicationReminderRepository repository;
    private final MedicationReminderNotificationPort notifications;
    private final MedicationReminderPlanFactory factory;

    public ManageMedicationReminders(MedicationReminderRepository repository,
                                     MedicationReminderNotificationPort notifications,
                                     MedicationReminderPlanFactory factory) {
        this.repository = repository;
        this.notifications = notifications;
        this.factory = factory;
    }

    public MedicationReminderPage list(MedicationReminderActor actor, int page, int size) {
        MedicationReminderRules.patient(actor);
        MedicationReminderRules.page(page, size);
        return repository.list(actor.id(), page, size);
    }

    public MedicationReminderPlan create(MedicationReminderActor actor, MedicationReminderPlanDraft input) {
        MedicationReminderRules.patient(actor);
        var draft = factory.create(input.medicationId(), input.prescriptionItemId(), input.doseText(),
                input.startsOn(), input.endsOn(), input.timezone(), input.times());
        return repository.create(actor.id(), draft);
    }

    public MedicationReminderPlan patch(MedicationReminderActor actor, long planId,
                                        MedicationReminderPatch patch) {
        MedicationReminderRules.patient(actor);
        if (planId <= 0 || patch == null) throw new MedicationReminderFailure("INVALID_INPUT");
        var current = repository.find(actor.id(), planId);
        String status = patch.status() == null ? current.status() : patch.status();
        MedicationReminderRules.status(status);
        var draft = factory.create(current.medicationId(), current.prescriptionItemId(), current.doseText(),
                patch.startsOn() == null ? current.startsOn() : patch.startsOn(),
                patch.endsOn() == null ? current.endsOn() : patch.endsOn(),
                patch.timezone() == null ? current.timezone() : patch.timezone(),
                patch.times() == null ? current.times() : patch.times());
        boolean scheduleChanged = !draft.startsOn().equals(current.startsOn())
                || !java.util.Objects.equals(draft.endsOn(), current.endsOn())
                || !draft.timezone().equals(current.timezone())
                || !draft.times().equals(current.times());
        if (scheduleChanged && repository.hasIntakes(actor.id(), planId)) {
            throw new MedicationReminderFailure("CONFLICT");
        }
        if (scheduleChanged || "paused".equals(status)) cancelPending(actor.id(), planId);
        return repository.update(actor.id(), planId, draft, status);
    }

    public MedicationReminderPlan stop(MedicationReminderActor actor, long planId) {
        MedicationReminderRules.patient(actor);
        if (planId <= 0) throw new MedicationReminderFailure("INVALID_INPUT");
        cancelPending(actor.id(), planId);
        return repository.stop(actor.id(), planId);
    }

    private void cancelPending(long patientId, long planId) {
        long now = System.currentTimeMillis() / 1000;
        repository.pendingNotificationKeys(patientId, planId)
                .forEach(key -> notifications.cancelPending(key, now));
    }
}
