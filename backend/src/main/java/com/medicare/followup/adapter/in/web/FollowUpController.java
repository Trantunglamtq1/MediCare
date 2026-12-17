package com.medicare.followup.adapter.in.web;

import com.medicare.followup.application.model.FollowUpOrder;
import com.medicare.followup.application.usecase.ManageFollowUps;
import com.medicare.followup.domain.*;
import com.medicare.identity.application.model.SessionIdentity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class FollowUpController {
    private final ManageFollowUps usecase;

    public FollowUpController(ManageFollowUps usecase) { this.usecase = usecase; }

    public record Request(long startsAt, long endsAt, String notes) {}
    public record View(long id, String code, long encounterId, long patientId, long doctorId,
                       long startsAt, long endsAt, String notes, long createdAt) {
        static View of(FollowUpOrder x) { return new View(x.id(), x.code(), x.encounterId(), x.patientId(), x.doctorId(),
                x.startsAt(), x.endsAt(), x.notes(), x.createdAt()); }
    }

    private DoctorActor doctor(SessionIdentity a) { return a == null ? null : new DoctorActor(a.id(), a.roles()); }
    private PatientActor patient(SessionIdentity a) { return a == null ? null : new PatientActor(a.id(), a.roles()); }

    @PostMapping("/doctor/medical-records/{id}/follow-ups")
    public ResponseEntity<View> create(@AuthenticationPrincipal SessionIdentity a, @PathVariable long id,
                                       @RequestBody Request r) {
        return ResponseEntity.status(201).body(View.of(usecase.create(doctor(a), id, r.startsAt(), r.endsAt(), r.notes(), now())));
    }

    @GetMapping("/doctor/follow-ups")
    public List<View> doctorList(@AuthenticationPrincipal SessionIdentity a,
                                 @RequestParam(defaultValue = "50") int limit,
                                 @RequestParam(defaultValue = "0") int offset) {
        return usecase.doctorList(doctor(a), limit, offset).stream().map(View::of).toList();
    }

    @GetMapping("/me/follow-ups")
    public List<View> patientList(@AuthenticationPrincipal SessionIdentity a,
                                  @RequestParam(defaultValue = "50") int limit,
                                  @RequestParam(defaultValue = "0") int offset) {
        return usecase.patientList(patient(a), limit, offset).stream().map(View::of).toList();
    }

    private long now() { return System.currentTimeMillis() / 1000; }
}
