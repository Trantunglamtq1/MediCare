package com.medicare.visits.adapter.in.web;

import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.visits.application.model.Visit;
import com.medicare.visits.application.model.VisitPage;
import com.medicare.visits.application.usecase.VisitHistory;
import com.medicare.visits.domain.PatientActor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/me/visits")
public class VisitHistoryController {
    private final VisitHistory usecase;

    public VisitHistoryController(VisitHistory usecase) { this.usecase = usecase; }

    public record View(long id, String code, long encounterId, long doctorId, String doctorName,
                       long clinicId, String clinicName, long startsAt, long endsAt,
                       String status, String recordStatus) {
        static View of(Visit x) { return new View(x.id(), x.code(), x.encounterId(), x.doctorId(), x.doctorName(),
                x.clinicId(), x.clinicName(), x.startsAt(), x.endsAt(), x.status(), x.recordStatus()); }
    }

    public record PageView(List<View> items, int page, int size, long total) {
        static PageView of(VisitPage x) { return new PageView(x.items().stream().map(View::of).toList(), x.page(), x.size(), x.total()); }
    }

    private PatientActor actor(SessionIdentity a) { return a == null ? null : new PatientActor(a.id(), a.roles()); }

    @GetMapping
    public PageView list(@AuthenticationPrincipal SessionIdentity a,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "20") int size,
                         @RequestParam(required = false) Long from,
                         @RequestParam(required = false) Long to,
                         @RequestParam(required = false) String status) {
        return PageView.of(usecase.list(actor(a), page, size, from, to, status, now()));
    }

    @GetMapping("/{id}")
    public View get(@AuthenticationPrincipal SessionIdentity a, @PathVariable long id) {
        return View.of(usecase.get(actor(a), id, now()));
    }

    private long now() { return System.currentTimeMillis() / 1000; }
}
