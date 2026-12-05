package com.medicare.patients.adapter.in.web;

import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.identity.domain.AdminActor;
import com.medicare.patients.application.model.PatientAccountView;
import com.medicare.patients.application.usecase.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/patients")
public class PatientAccountController {
    private final ListPatientAccounts list;
    private final GetPatientAccount get;
    private final SetPatientStatus status;
    public PatientAccountController(ListPatientAccounts list, GetPatientAccount get, SetPatientStatus status) {
        this.list = list; this.get = get; this.status = status;
    }
    public record PatientResponse(long id, String email, String fullName, String phone, String status,
                                  Long patientId, String patientCode) {
        static PatientResponse of(PatientAccountView view) {
            return new PatientResponse(view.id(), view.email(), view.fullName(), view.phone(), view.status(), view.patientId(), view.patientCode());
        }
    }
    public record PageResponse(List<PatientResponse> items, int page, int size, long total) {}
    public record StatusRequest(String status) { @Override public String toString() { return "PatientStatusRequest[redacted]"; } }
    private AdminActor actor(SessionIdentity identity) { return new AdminActor(identity.id(), identity.roles()); }
    @GetMapping public PageResponse list(@AuthenticationPrincipal SessionIdentity identity,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size,
                                         @RequestParam(defaultValue = "") String q,
                                         @RequestParam(required = false) String status) {
        var result = list.execute(actor(identity), page, size, q, status);
        return new PageResponse(result.items().stream().map(PatientResponse::of).toList(), result.page(), result.size(), result.total());
    }
    @GetMapping("/{accountId}") public PatientResponse get(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long accountId) {
        return PatientResponse.of(get.execute(actor(identity), accountId));
    }
    @PatchMapping("/{accountId}/status") public PatientResponse status(@AuthenticationPrincipal SessionIdentity identity,
                                                        @PathVariable long accountId, @RequestBody StatusRequest body) {
        return PatientResponse.of(status.execute(actor(identity), accountId, body.status()));
    }
}
