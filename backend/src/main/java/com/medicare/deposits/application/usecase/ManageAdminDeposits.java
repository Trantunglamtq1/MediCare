package com.medicare.deposits.application.usecase;

import com.medicare.deposits.application.model.DepositPage;
import com.medicare.deposits.application.port.out.DepositRepository;
import com.medicare.deposits.domain.DepositActor;
import com.medicare.deposits.domain.DepositFailure;
import com.medicare.deposits.domain.DepositOrder;
import com.medicare.deposits.domain.DepositRules;

public final class ManageAdminDeposits {
    private final DepositRepository deposits;

    public ManageAdminDeposits(DepositRepository deposits) {
        this.deposits = deposits;
    }

    public DepositPage list(DepositActor actor, String status, String query, int page, int size, long nowEpochSeconds) {
        requireAdmin(actor);
        if (page < 0 || size < 1 || size > 100) throw new DepositFailure("INVALID_INPUT");
        String validStatus = DepositRules.validOptionalStatus(status);
        String q = query == null ? "" : query.trim();
        deposits.expireOverdue(nowEpochSeconds);
        return deposits.listAll(validStatus, q, page, size);
    }

    public DepositOrder confirmPaid(
            DepositActor actor,
            long depositId,
            long expectedVersion,
            String providerReference,
            long nowEpochSeconds
    ) {
        requireAdmin(actor);
        if (depositId <= 0 || expectedVersion < 0) throw new DepositFailure("INVALID_INPUT");
        deposits.expireOverdue(nowEpochSeconds);
        DepositOrder current = deposits.findById(depositId)
                .orElseThrow(() -> new DepositFailure("NOT_FOUND"));
        DepositRules.ensurePayable(current, nowEpochSeconds);
        String ref = (providerReference == null || providerReference.isBlank())
                ? "ADM-" + current.code() + "-" + nowEpochSeconds
                : DepositRules.validLabel(providerReference, 2, 100);
        return deposits.markPaid(depositId, expectedVersion, ref, "paid_admin", actor.id(), nowEpochSeconds);
    }

    public DepositOrder refund(
            DepositActor actor,
            long depositId,
            long expectedVersion,
            String reason,
            long nowEpochSeconds
    ) {
        requireAdmin(actor);
        if (depositId <= 0 || expectedVersion < 0) throw new DepositFailure("INVALID_INPUT");
        String validReason = DepositRules.validReason(reason);
        deposits.expireOverdue(nowEpochSeconds);
        DepositOrder current = deposits.findById(depositId)
                .orElseThrow(() -> new DepositFailure("NOT_FOUND"));
        DepositRules.ensureRefundable(current);
        return deposits.markRefunded(depositId, expectedVersion, validReason, actor.id(), nowEpochSeconds);
    }

    private static void requireAdmin(DepositActor actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new DepositFailure("FORBIDDEN");
        }
    }
}
