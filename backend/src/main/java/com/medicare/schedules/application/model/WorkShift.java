package com.medicare.schedules.application.model;
public record WorkShift(long id,long assignmentId,long clinicId,String clinicName,long startsAt,long endsAt,String status) {}
