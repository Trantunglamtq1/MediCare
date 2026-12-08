package com.medicare.booking.application.model;
public record BookingView(long id,String code,long patientId,long shiftId,long clinicId,long doctorId,long startsAt,long endsAt,String status,String reason,long version){}
