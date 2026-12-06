package com.medicare.schedules.adapter.in.web;
import com.medicare.identity.application.model.SessionIdentity; import com.medicare.schedules.application.model.WorkShift; import com.medicare.schedules.application.usecase.ManageWorkShifts; import com.medicare.schedules.domain.ScheduleActor; import org.springframework.http.*; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/v1/doctor/work-shifts")
public class ScheduleController { private final ManageWorkShifts usecase; public ScheduleController(ManageWorkShifts usecase){this.usecase=usecase;}
 public record ShiftRequest(long clinicId,long startsAt,long endsAt){} public record ShiftResponse(long id,long assignmentId,long clinicId,String clinicName,long startsAt,long endsAt,String status){static ShiftResponse of(WorkShift x){return new ShiftResponse(x.id(),x.assignmentId(),x.clinicId(),x.clinicName(),x.startsAt(),x.endsAt(),x.status());}}
 private ScheduleActor actor(SessionIdentity a){return new ScheduleActor(a.id(),a.roles());}
 @GetMapping public List<ShiftResponse> list(@AuthenticationPrincipal SessionIdentity a,@RequestParam long from,@RequestParam long to){return usecase.list(actor(a),from,to).stream().map(ShiftResponse::of).toList();}
 @PostMapping public ResponseEntity<ShiftResponse> create(@AuthenticationPrincipal SessionIdentity a,@RequestBody ShiftRequest r){var x=usecase.create(actor(a),r.clinicId(),r.startsAt(),r.endsAt());return ResponseEntity.status(201).body(ShiftResponse.of(x));}
 @PatchMapping("/{id}") public ShiftResponse update(@AuthenticationPrincipal SessionIdentity a,@PathVariable long id,@RequestBody ShiftRequest r){return ShiftResponse.of(usecase.update(actor(a),id,r.startsAt(),r.endsAt()));}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void cancel(@AuthenticationPrincipal SessionIdentity a,@PathVariable long id){usecase.cancel(actor(a),id);}
}
