package com.medicare.visits.domain;

public final class VisitFailure extends RuntimeException {
    public VisitFailure(String code) {
        super(code);
    }
}
