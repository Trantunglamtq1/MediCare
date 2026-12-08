package com.medicare.booking.application.model;
public record ShiftAvailability(long id,long clinicId,long doctorId,String doctorName,long startsAt,long endsAt){}
