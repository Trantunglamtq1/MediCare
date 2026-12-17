package com.medicare.deposits.adapter.in.web;

import com.medicare.deposits.application.model.DepositPage;
import com.medicare.deposits.application.usecase.ManageDepositSettings;
import com.medicare.deposits.application.usecase.ManagePatientDeposits;
import com.medicare.deposits.domain.DepositActor;
import com.medicare.deposits.domain.DepositOrder;
import com.medicare.deposits.domain.DepositSettings;
import com.medicare.identity.application.model.SessionIdentity;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me")
public class PatientDepositController {
    private final ManagePatientDeposits usecase;
    private final ManageDepositSettings settings;

    public PatientDepositController(ManagePatientDeposits usecase, ManageDepositSettings settings) {
        this.usecase = usecase;
        this.settings = settings;
    }

    public record CreateRequest(Long amountMinor) {}
    public record VersionRequest(long version) {}

    public record SettingsView(
            long defaultAmountMinor,
            String currency,
            int expiryMinutes,
            String bankBin,
            String bankName,
            String accountNumber,
            String accountHolder,
            long updatedAt
    ) {
        static SettingsView of(DepositSettings s) {
            return new SettingsView(s.defaultAmountMinor(), s.currency(), s.expiryMinutes(),
                    s.bankBin(), s.bankName(), s.accountNumber(), s.accountHolder(), s.updatedAt());
        }
    }

    public record DepositView(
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
            String providerReference,
            String refundReason,
            long version,
            long expiresAt,
            Long paidAt,
            Long refundedAt,
            long createdAt
    ) {
        public static DepositView of(DepositOrder d) {
            return new DepositView(
                    d.id(), d.code(), d.appointmentId(), d.appointmentCode(), d.patientId(), d.patientName(),
                    d.amountMinor(), d.currency(), d.status(), d.provider(),
                    d.bankBin(), d.bankName(), d.accountNumber(), d.accountHolder(),
                    d.transferContent(), d.qrPayload(), d.providerReference(), d.refundReason(),
                    d.version(), d.expiresAt(), d.paidAt(), d.refundedAt(), d.createdAt()
            );
        }
    }

    public record DepositPageView(List<DepositView> items, int page, int size, long total) {
        public static DepositPageView of(DepositPage p) {
            return new DepositPageView(p.items().stream().map(DepositView::of).toList(), p.page(), p.size(), p.total());
        }
    }

    @GetMapping("/deposit-settings")
    public SettingsView getSettings(@AuthenticationPrincipal SessionIdentity identity) {
        return SettingsView.of(settings.getForAuthenticated(actor(identity)));
    }

    @PostMapping("/appointments/{appointmentId}/deposit")
    public ResponseEntity<DepositView> create(
            @AuthenticationPrincipal SessionIdentity identity,
            @PathVariable long appointmentId,
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @RequestBody(required = false) CreateRequest request
    ) {
        String effectiveKey = (key == null || key.isBlank()) ? "dep-" + UUID.randomUUID() : key;
        Long amount = request == null ? null : request.amountMinor();
        var result = usecase.createForAppointment(actor(identity), appointmentId, amount, effectiveKey, now());
        return ResponseEntity.status(result.created() ? 201 : 200).body(DepositView.of(result.deposit()));
    }

    @GetMapping("/deposits")
    public DepositPageView list(
            @AuthenticationPrincipal SessionIdentity identity,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return DepositPageView.of(usecase.list(actor(identity), status, page, size, now()));
    }

    @GetMapping("/deposits/{id}")
    public DepositView get(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        return DepositView.of(usecase.get(actor(identity), id, now()));
    }

    @PostMapping("/deposits/{id}/confirm-sandbox")
    public DepositView confirmSandbox(
            @AuthenticationPrincipal SessionIdentity identity,
            @PathVariable long id,
            @RequestBody VersionRequest request
    ) {
        long version = request == null ? -1 : request.version();
        return DepositView.of(usecase.confirmSandbox(actor(identity), id, version, now()));
    }

    @PostMapping("/deposits/{id}/cancel")
    public DepositView cancel(
            @AuthenticationPrincipal SessionIdentity identity,
            @PathVariable long id,
            @RequestBody VersionRequest request
    ) {
        long version = request == null ? -1 : request.version();
        return DepositView.of(usecase.cancel(actor(identity), id, version, now()));
    }

    private DepositActor actor(SessionIdentity identity) {
        return identity == null ? null : new DepositActor(identity.id(), identity.roles());
    }

    private long now() {
        return System.currentTimeMillis() / 1000;
    }
}
