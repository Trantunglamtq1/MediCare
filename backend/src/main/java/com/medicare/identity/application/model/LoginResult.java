package com.medicare.identity.application.model;

public record LoginResult(String token, SessionIdentity identity) {
    @Override public String toString() { return "LoginResult[redacted]"; }
}
