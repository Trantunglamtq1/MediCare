package com.medicare.followup.domain;

public final class FollowUpFailure extends RuntimeException {
    public FollowUpFailure(String message) {
        super(message);
    }
}
