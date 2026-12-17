package com.medicare.schedules.domain;
public record TimeRange(long startsAt, long endsAt) {
 public TimeRange { if(startsAt<=0 || endsAt<=startsAt) throw new ScheduleFailure("INVALID_INPUT"); }
}
