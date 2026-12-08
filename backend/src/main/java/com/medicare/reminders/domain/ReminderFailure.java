package com.medicare.reminders.domain;

public final class ReminderFailure extends RuntimeException {
    public ReminderFailure(String code) { super(code); }
}
