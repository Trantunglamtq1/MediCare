package com.medicare.identity.domain;

public final class IdentityFailure extends RuntimeException {
    private final String code;
    private final long retryAfter;
    public IdentityFailure(String code) { this(code, 0); }
    public IdentityFailure(String code, long retryAfter) {
        super(code); this.code = code; this.retryAfter = retryAfter;
    }
    public String code() { return code; }
    public long retryAfter() { return retryAfter; }
}
