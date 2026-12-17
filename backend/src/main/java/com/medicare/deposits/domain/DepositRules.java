package com.medicare.deposits.domain;

import java.util.Set;
import java.util.regex.Pattern;

public final class DepositRules {
    public static final long MIN_AMOUNT_MINOR = 10_000L;
    public static final long MAX_AMOUNT_MINOR = 100_000_000L;
    public static final int MIN_EXPIRY_MINUTES = 5;
    public static final int MAX_EXPIRY_MINUTES = 1440;
    public static final String CURRENCY_VND = "VND";

    private static final Pattern KEY_PATTERN = Pattern.compile("[A-Za-z0-9._:-]{8,100}");
    private static final Pattern BIN_PATTERN = Pattern.compile("[0-9]{6,12}");
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile("[A-Za-z0-9]{4,34}");
    private static final Set<String> STATUSES = Set.of("pending", "paid", "expired", "cancelled", "refunded");

    private DepositRules() {}

    public static long validAmount(long amountMinor) {
        if (amountMinor < MIN_AMOUNT_MINOR || amountMinor > MAX_AMOUNT_MINOR) {
            throw new DepositFailure("INVALID_INPUT");
        }
        return amountMinor;
    }

    public static int validExpiryMinutes(int minutes) {
        if (minutes < MIN_EXPIRY_MINUTES || minutes > MAX_EXPIRY_MINUTES) {
            throw new DepositFailure("INVALID_INPUT");
        }
        return minutes;
    }

    public static String validRequestKey(String key) {
        if (key == null || !KEY_PATTERN.matcher(key.trim()).matches()) {
            throw new DepositFailure("INVALID_INPUT");
        }
        return key.trim();
    }

    public static String validBankBin(String bin) {
        if (bin == null || !BIN_PATTERN.matcher(bin.trim()).matches()) {
            throw new DepositFailure("INVALID_INPUT");
        }
        return bin.trim();
    }

    public static String validAccountNumber(String account) {
        if (account == null || !ACCOUNT_PATTERN.matcher(account.trim()).matches()) {
            throw new DepositFailure("INVALID_INPUT");
        }
        return account.trim();
    }

    public static String validLabel(String value, int min, int max) {
        if (value == null) throw new DepositFailure("INVALID_INPUT");
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new DepositFailure("INVALID_INPUT");
        }
        return trimmed;
    }

    public static String validOptionalStatus(String status) {
        if (status == null || status.isBlank()) return null;
        String normalized = status.trim().toLowerCase();
        if (!STATUSES.contains(normalized)) throw new DepositFailure("INVALID_INPUT");
        return normalized;
    }

    public static String validReason(String reason) {
        if (reason == null || reason.isBlank()) throw new DepositFailure("INVALID_INPUT");
        String trimmed = reason.trim();
        if (trimmed.length() > 500) throw new DepositFailure("INVALID_INPUT");
        return trimmed;
    }

    public static void ensurePayable(DepositOrder deposit, long nowEpochSeconds) {
        if (!"pending".equals(deposit.status())) {
            throw new DepositFailure("INVALID_STATE");
        }
        if (deposit.expiresAt() <= nowEpochSeconds) {
            throw new DepositFailure("DEPOSIT_EXPIRED");
        }
    }

    public static void ensureCancellable(DepositOrder deposit) {
        if (!"pending".equals(deposit.status())) {
            throw new DepositFailure("INVALID_STATE");
        }
    }

    public static void ensureRefundable(DepositOrder deposit) {
        if (!"paid".equals(deposit.status())) {
            throw new DepositFailure("INVALID_STATE");
        }
    }
}
