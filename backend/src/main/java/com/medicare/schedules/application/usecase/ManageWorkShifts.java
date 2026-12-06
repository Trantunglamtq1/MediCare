package com.medicare.schedules.application.usecase;
import com.medicare.schedules.application.model.WorkShift;
import com.medicare.schedules.application.port.out.ScheduleRepository;
import com.medicare.schedules.domain.*;
import java.util.List;
public final class ManageWorkShifts {
 private final ScheduleRepository repo; public ManageWorkShifts(ScheduleRepository repo){this.repo=repo;}
 public List<WorkShift> list(ScheduleActor actor,long from,long to){check(actor);range(actor.id(),from,to);return repo.list(actor.id(),from,to);}
 public WorkShift create(ScheduleActor actor,long clinic,long from,long to){check(actor);new TimeRange(from,to); if(clinic<=0)throw new ScheduleFailure("INVALID_INPUT");return repo.create(actor.id(),clinic,from,to);}
 public WorkShift update(ScheduleActor actor,long id,long from,long to){check(actor);new TimeRange(from,to); if(id<=0)throw new ScheduleFailure("INVALID_INPUT");return repo.update(actor.id(),id,from,to);}
 public void cancel(ScheduleActor actor,long id){check(actor);if(id<=0)throw new ScheduleFailure("INVALID_INPUT");repo.cancel(actor.id(),id);}
 private void check(ScheduleActor actor){if(actor==null||!actor.isDoctorOnly())throw new ScheduleFailure("FORBIDDEN");}
 private void range(long actor,long from,long to){if(actor<=0||from<=0||to<=from)throw new ScheduleFailure("INVALID_INPUT");}
}
