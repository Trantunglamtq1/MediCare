package com.medicare.deposits.domain;

public record DepositSettings(
        long defaultAmountMinor,
        String currency,
        int expiryMinutes,
        String bankBin,
        String bankName,
        String accountNumber,
        String accountHolder,
        long updatedAt
) {
    public static DepositSettings validated(
            long defaultAmountMinor,
            int expiryMinutes,
            String bankBin,
            String bankName,
            String accountNumber,
            String accountHolder,
            long updatedAt
    ) {
        return new DepositSettings(
                DepositRules.validAmount(defaultAmountMinor),
                DepositRules.CURRENCY_VND,
                DepositRules.validExpiryMinutes(expiryMinutes),
                DepositRules.validBankBin(bankBin),
                DepositRules.validLabel(bankName, 2, 100),
                DepositRules.validAccountNumber(accountNumber),
                DepositRules.validLabel(accountHolder, 2, 100).toUpperCase(),
                updatedAt
        );
    }
}
