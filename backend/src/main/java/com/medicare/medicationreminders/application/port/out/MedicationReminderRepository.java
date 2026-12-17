package com.medicare.medicationreminders.application.port.out;

import com.medicare.medicationreminders.application.model.*;
import com.medicare.medicationreminders.domain.MedicationReminderPlanDraft;

import java.util.List;

public interface MedicationReminderRepository {
    MedicationReminderPage list(long patientId, int page, int size);
    MedicationReminderPlan find(long patientId, long planId);
    MedicationReminderPlan create(long patientId, MedicationReminderPlanDraft draft);
    MedicationReminderPlan update(long patientId, long planId, MedicationReminderPlanDraft draft, String status);
    MedicationReminderPlan stop(long patientId, long planId);
    boolean hasIntakes(long patientId, long planId);
    MedicationIntake recordIntake(long patientId, long planId, long scheduledAt, String status, long now);
    MedicationIntakePage listIntakes(long patientId, long planId, int page, int size);
    List<MedicationReminderCandidate> dueCandidates(long now, int limit);
    List<String> pendingNotificationKeys(long patientId, long planId);
}
