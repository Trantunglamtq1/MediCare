package com.medicare.schedules.domain;
import java.util.Set;
public record ScheduleActor(long id, Set<String> roles){public ScheduleActor{roles=Set.copyOf(roles);} public boolean isDoctorOnly(){return id>0&&roles.equals(Set.of("doctor"));}}
