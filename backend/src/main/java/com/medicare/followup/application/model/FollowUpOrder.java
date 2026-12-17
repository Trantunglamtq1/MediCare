package com.medicare.followup.application.model;

import com.medicare.followup.domain.FollowUpFailure;

public record FollowUpOrder(long id, String code, long encounterId, long patientId, long doctorId,
                            long startsAt, long endsAt, String notes, long createdAt) {
    public static FollowUpOrder draft(long encounterId, long startsAt, long endsAt, String notes, long now) {
        if (encounterId <= 0 || startsAt <= 0 || endsAt <= startsAt || startsAt < now
                || notes == null || notes.isBlank() || notes.trim().length() > 2000) {
            throw new FollowUpFailure("INVALID_INPUT");
        }
        return new FollowUpOrder(0, "", encounterId, 0, 0, startsAt, endsAt, notes.trim(), now);
    }
}
