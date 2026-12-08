package com.medicare.visits.application.model;

public record Visit(long id, String code, long encounterId, long doctorId, String doctorName,
                    long clinicId, String clinicName, long startsAt, long endsAt,
                    String status, String recordStatus) {}
