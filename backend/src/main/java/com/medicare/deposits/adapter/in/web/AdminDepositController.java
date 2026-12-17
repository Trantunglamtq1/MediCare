package com.medicare.deposits.adapter.in.web;

import com.medicare.deposits.application.usecase.ManageAdminDeposits;
import com.medicare.deposits.application.usecase.ManageDepositSettings;
import com.medicare.deposits.domain.DepositActor;
import com.medicare.identity.application.model.SessionIdentity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminDepositController {
    private final ManageAdminDeposits deposits;
    private final ManageDepositSettings settings;

    public AdminDepositController(ManageAdminDeposits deposits, ManageDepositSettings settings) {
        this.deposits = deposits;
        this.settings = settings;
    }

    public record SettingsRequest(
            long defaultAmountMinor,
            int expiryMinutes,
            String bankBin,
            String bankName,
            String accountNumber,
            String accountHolder
    ) {}

    public record ConfirmRequest(long version, String providerReference) {}
    public record RefundRequest(long version, String reason) {}

    @GetMapping("/deposit-settings")
    public PatientDepositController.SettingsView getSettings(@AuthenticationPrincipal SessionIdentity identity) {
        return PatientDepositController.SettingsView.of(settings.getForAuthenticated(actor(identity)));
    }

    @PutMapping("/deposit-settings")
    public PatientDepositController.SettingsView updateSettings(
            @AuthenticationPrincipal SessionIdentity identity,
            @RequestBody SettingsRequest request
    ) {
        if (request == null) throw new com.medicare.deposits.domain.DepositFailure("INVALID_INPUT");
        var updated = settings.update(
                actor(identity),
                request.defaultAmountMinor(),
                request.expiryMinutes(),
                request.bankBin(),
                request.bankName(),
                request.accountNumber(),
                request.accountHolder(),
                now()
        );
        return PatientDepositController.SettingsView.of(updated);
    }

    @GetMapping("/deposits")
    public PatientDepositController.DepositPageView list(
            @AuthenticationPrincipal SessionIdentity identity,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return PatientDepositController.DepositPageView.of(deposits.list(actor(identity), status, q, page, size, now()));
    }

    @PostMapping("/deposits/{id}/confirm")
    public PatientDepositController.DepositView confirm(
            @AuthenticationPrincipal SessionIdentity identity,
            @PathVariable long id,
            @RequestBody ConfirmRequest request
    ) {
        long version = request == null ? -1 : request.version();
        String ref = request == null ? null : request.providerReference();
        return PatientDepositController.DepositView.of(deposits.confirmPaid(actor(identity), id, version, ref, now()));
    }

    @PostMapping("/deposits/{id}/refund")
    public PatientDepositController.DepositView refund(
            @AuthenticationPrincipal SessionIdentity identity,
            @PathVariable long id,
            @RequestBody RefundRequest request
    ) {
        long version = request == null ? -1 : request.version();
        String reason = request == null ? null : request.reason();
        return PatientDepositController.DepositView.of(deposits.refund(actor(identity), id, version, reason, now()));
    }

    private DepositActor actor(SessionIdentity identity) {
        return identity == null ? null : new DepositActor(identity.id(), identity.roles());
    }

    private long now() {
        return System.currentTimeMillis() / 1000;
    }
}
