package com.medicare.deposits.domain;

public record DepositOrder(
        long id,
        String code,
        long appointmentId,
        String appointmentCode,
        long patientId,
        String patientName,
        long amountMinor,
        String currency,
        String status,
        String provider,
        String bankBin,
        String bankName,
        String accountNumber,
        String accountHolder,
        String transferContent,
        String qrPayload,
        String requestKey,
        String providerReference,
        String refundReason,
        long version,
        long expiresAt,
        Long paidAt,
        Long refundedAt,
        long createdAt,
        long updatedAt
) {
    public static DepositOrder createPending(
            String code,
            long appointmentId,
            String appointmentCode,
            long patientId,
            String patientName,
            long amountMinor,
            DepositSettings settings,
            String transferContent,
            String qrPayload,
            String requestKey,
            long nowEpochSeconds
    ) {
        long validAmount = DepositRules.validAmount(amountMinor);
        long expiresAt = nowEpochSeconds + settings.expiryMinutes() * 60L;
        return new DepositOrder(
                0L,
                code,
                appointmentId,
                appointmentCode,
                patientId,
                patientName,
                validAmount,
                DepositRules.CURRENCY_VND,
                "pending",
                "vietqr_sandbox",
                settings.bankBin(),
                settings.bankName(),
                settings.accountNumber(),
                settings.accountHolder(),
                transferContent,
                qrPayload,
                requestKey,
                null,
                null,
                0L,
                expiresAt,
                null,
                null,
                nowEpochSeconds,
                nowEpochSeconds
        );
    }
}
