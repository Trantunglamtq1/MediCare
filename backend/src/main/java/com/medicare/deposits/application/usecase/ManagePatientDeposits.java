package com.medicare.deposits.application.usecase;

import com.medicare.deposits.application.model.DepositPage;
import com.medicare.deposits.application.port.out.DepositRepository;
import com.medicare.deposits.application.port.out.DepositSettingsRepository;
import com.medicare.deposits.application.port.out.QrPayloadGenerator;
import com.medicare.deposits.domain.DepositActor;
import com.medicare.deposits.domain.DepositFailure;
import com.medicare.deposits.domain.DepositOrder;
import com.medicare.deposits.domain.DepositRules;

import java.util.UUID;

public final class ManagePatientDeposits {
    public record CreateResult(DepositOrder deposit, boolean created) {}

    private final DepositRepository deposits;
    private final DepositSettingsRepository settings;
    private final QrPayloadGenerator qrGenerator;

    public ManagePatientDeposits(
            DepositRepository deposits,
            DepositSettingsRepository settings,
            QrPayloadGenerator qrGenerator
    ) {
        this.deposits = deposits;
        this.settings = settings;
        this.qrGenerator = qrGenerator;
    }

    public CreateResult createForAppointment(
            DepositActor actor,
            long appointmentId,
            Long requestedAmountMinor,
            String requestKey,
            long nowEpochSeconds
    ) {
        requirePatient(actor);
        if (appointmentId <= 0) throw new DepositFailure("INVALID_INPUT");
        String validKey = DepositRules.validRequestKey(requestKey);

        deposits.expireOverdue(nowEpochSeconds);
        var appointment = deposits.findOwnedAppointment(actor.id(), appointmentId)
                .orElseThrow(() -> new DepositFailure("NOT_FOUND"));
        if ("cancelled".equals(appointment.status()) || "completed".equals(appointment.status()) || "no_show".equals(appointment.status())) {
            throw new DepositFailure("INVALID_STATE");
        }

        var cfg = settings.get();
        long amount = requestedAmountMinor == null ? cfg.defaultAmountMinor() : DepositRules.validAmount(requestedAmountMinor);

        var replay = deposits.findByPatientAndRequestKey(appointment.patientId(), validKey);
        if (replay.isPresent()) {
            var existing = replay.get();
            if (existing.appointmentId() != appointmentId || existing.amountMinor() != amount) {
                throw new DepositFailure("IDEMPOTENCY_CONFLICT");
            }
            return new CreateResult(existing, false);
        }

        var existingForAppt = deposits.findActivePendingOrPaidForAppointment(appointmentId);
        if (existingForAppt.isPresent()) {
            var active = existingForAppt.get();
            if ("paid".equals(active.status())) {
                throw new DepositFailure("ALREADY_PAID");
            }
            if (active.amountMinor() == amount) {
                return new CreateResult(active, false);
            }
            throw new DepositFailure("CONFLICT");
        }

        String shortSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        String code = "DEP-" + shortSuffix;
        String transferContent = "MEDICARE " + code;
        String qrPayload = qrGenerator.generateVietQr(cfg.bankBin(), cfg.accountNumber(), amount, transferContent);

        DepositOrder draft = DepositOrder.createPending(
                code,
                appointment.appointmentId(),
                appointment.appointmentCode(),
                appointment.patientId(),
                appointment.patientName(),
                amount,
                cfg,
                transferContent,
                qrPayload,
                validKey,
                nowEpochSeconds
        );
        return new CreateResult(deposits.create(draft, actor.id()), true);
    }

    public DepositPage list(DepositActor actor, String status, int page, int size, long nowEpochSeconds) {
        requirePatient(actor);
        if (page < 0 || size < 1 || size > 100) throw new DepositFailure("INVALID_INPUT");
        String validStatus = DepositRules.validOptionalStatus(status);
        deposits.expireOverdue(nowEpochSeconds);
        return deposits.listOwned(actor.id(), validStatus, page, size);
    }

    public DepositOrder get(DepositActor actor, long depositId, long nowEpochSeconds) {
        requirePatient(actor);
        if (depositId <= 0) throw new DepositFailure("INVALID_INPUT");
        deposits.expireOverdue(nowEpochSeconds);
        return deposits.findOwned(actor.id(), depositId)
                .orElseThrow(() -> new DepositFailure("NOT_FOUND"));
    }

    public DepositOrder confirmSandbox(DepositActor actor, long depositId, long expectedVersion, long nowEpochSeconds) {
        requirePatient(actor);
        if (depositId <= 0 || expectedVersion < 0) throw new DepositFailure("INVALID_INPUT");
        deposits.expireOverdue(nowEpochSeconds);
        DepositOrder current = deposits.findOwned(actor.id(), depositId)
                .orElseThrow(() -> new DepositFailure("NOT_FOUND"));
        DepositRules.ensurePayable(current, nowEpochSeconds);
        String providerRef = "SBX-" + current.code() + "-" + nowEpochSeconds;
        return deposits.markPaid(depositId, expectedVersion, providerRef, "paid_sandbox", actor.id(), nowEpochSeconds);
    }

    public DepositOrder cancel(DepositActor actor, long depositId, long expectedVersion, long nowEpochSeconds) {
        requirePatient(actor);
        if (depositId <= 0 || expectedVersion < 0) throw new DepositFailure("INVALID_INPUT");
        deposits.expireOverdue(nowEpochSeconds);
        DepositOrder current = deposits.findOwned(actor.id(), depositId)
                .orElseThrow(() -> new DepositFailure("NOT_FOUND"));
        DepositRules.ensureCancellable(current);
        return deposits.markCancelled(depositId, expectedVersion, actor.id(), nowEpochSeconds);
    }

    private static void requirePatient(DepositActor actor) {
        if (actor == null || !actor.isPatientOnly()) {
            throw new DepositFailure("FORBIDDEN");
        }
    }
}
