package com.medicare.medicationreminders.adapter.in.web;

import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.medicationreminders.application.model.*;
import com.medicare.medicationreminders.application.usecase.*;
import com.medicare.medicationreminders.domain.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/me/medication-reminders")
public class MedicationReminderController {
    private final ManageMedicationReminders plans;
    private final ManageMedicationIntakes intakes;

    public MedicationReminderController(ManageMedicationReminders plans, ManageMedicationIntakes intakes) {
        this.plans = plans;
        this.intakes = intakes;
    }

    public record TimeRequest(String localTime, int weekdaysMask) {
        MedicationReminderTime model() { return new MedicationReminderTime(null, localTime, weekdaysMask); }
    }

    public record PlanRequest(Long medicationId, Long prescriptionItemId, String doseText,
                              String startsOn, String endsOn, String timezone, List<TimeRequest> times) {
        MedicationReminderPlanDraft createDraft() {
            return new MedicationReminderPlanDraft(medicationId == null ? 0 : medicationId, prescriptionItemId, doseText,
                    parseRequired(startsOn), endsOn == null ? null : parse(endsOn), timezone,
                    times == null ? null : times.stream().map(TimeRequest::model).toList());
        }
    }

    public record PatchRequest(String startsOn, String endsOn, String timezone,
                               List<TimeRequest> times, String status) {
        MedicationReminderPatch model() {
            return new MedicationReminderPatch(startsOn == null ? null : parse(startsOn),
                    endsOn == null ? null : parse(endsOn), timezone,
                    times == null ? null : times.stream().map(TimeRequest::model).toList(), status);
        }
    }

    public record IntakeRequest(long scheduledAt, String status) {}

    public record TimeView(String localTime, int weekdaysMask) {
        static TimeView of(MedicationReminderTime value) { return new TimeView(value.localTime(), value.weekdaysMask()); }
    }

    public record PlanView(long id, long medicationId, Long prescriptionItemId, String medicationCode,
                           String medicationName, String doseText, String startsOn, String endsOn,
                           String timezone, String status, List<TimeView> times) {
        static PlanView of(MedicationReminderPlan value) {
            return new PlanView(value.id(), value.medicationId(), value.prescriptionItemId(), value.medicationCode(),
                    value.medicationName(), value.doseText(), value.startsOn().toString(),
                    value.endsOn() == null ? null : value.endsOn().toString(), value.timezone(), value.status(),
                    value.times().stream().map(TimeView::of).toList());
        }
    }

    public record PlanPageView(List<PlanView> items, int page, int size, long total) {
        static PlanPageView of(MedicationReminderPage value) {
            return new PlanPageView(value.items().stream().map(PlanView::of).toList(), value.page(), value.size(), value.total());
        }
    }

    public record IntakeView(long id, long planId, long scheduledAt, String status, Long takenAt,
                             String doseSnapshot, long recordedBy, long createdAt) {
        static IntakeView of(MedicationIntake value) {
            return new IntakeView(value.id(), value.planId(), value.scheduledAt(), value.status(), value.takenAt(),
                    value.doseSnapshot(), value.recordedBy(), value.createdAt());
        }
    }

    public record IntakePageView(List<IntakeView> items, int page, int size, long total) {
        static IntakePageView of(MedicationIntakePage value) {
            return new IntakePageView(value.items().stream().map(IntakeView::of).toList(), value.page(), value.size(), value.total());
        }
    }

    @GetMapping
    public PlanPageView list(@AuthenticationPrincipal SessionIdentity identity,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size) {
        return PlanPageView.of(plans.list(actor(identity), page, size));
    }

    @PostMapping
    public PlanView create(@AuthenticationPrincipal SessionIdentity identity, @RequestBody PlanRequest request) {
        if (request == null) throw new MedicationReminderFailure("INVALID_INPUT");
        return PlanView.of(plans.create(actor(identity), request.createDraft()));
    }

    @PatchMapping("/{id}")
    public PlanView patch(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id,
                          @RequestBody PatchRequest request) {
        if (request == null) throw new MedicationReminderFailure("INVALID_INPUT");
        return PlanView.of(plans.patch(actor(identity), id, request.model()));
    }

    @DeleteMapping("/{id}")
    public PlanView stop(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        return PlanView.of(plans.stop(actor(identity), id));
    }

    @PostMapping("/{id}/intakes")
    public IntakeView record(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id,
                             @RequestBody IntakeRequest request) {
        if (request == null) throw new MedicationReminderFailure("INVALID_INPUT");
        return IntakeView.of(intakes.record(actor(identity), id, request.scheduledAt(), request.status(), now()));
    }

    @GetMapping("/{id}/intakes")
    public IntakePageView history(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "50") int size) {
        return IntakePageView.of(intakes.list(actor(identity), id, page, size));
    }

    private MedicationReminderActor actor(SessionIdentity identity) {
        return identity == null ? null : new MedicationReminderActor(identity.id(), identity.roles());
    }

    private static LocalDate parseRequired(String value) { return parse(value); }
    private static LocalDate parse(String value) { return MedicationReminderRules.date(value); }
    private long now() { return System.currentTimeMillis() / 1000; }
}
