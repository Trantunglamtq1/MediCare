package com.medicare.deposits.domain;

public final class DepositFailure extends RuntimeException {
    public DepositFailure(String code) {
        super(code);
    }
}
