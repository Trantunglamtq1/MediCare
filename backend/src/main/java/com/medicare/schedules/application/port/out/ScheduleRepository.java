package com.medicare.schedules.application.port.out;
import com.medicare.schedules.application.model.WorkShift;
import java.util.*;
public interface ScheduleRepository {
 Optional<WorkShift> find(long actor,long id);
 List<WorkShift> list(long actor,long from,long to);
 WorkShift create(long actor,long clinicId,long startsAt,long endsAt);
 WorkShift update(long actor,long id,long startsAt,long endsAt);
 void cancel(long actor,long id);
}
