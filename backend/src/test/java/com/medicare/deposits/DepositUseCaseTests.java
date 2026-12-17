package com.medicare.deposits;

import com.medicare.deposits.application.model.DepositPage;
import com.medicare.deposits.application.port.out.DepositRepository;
import com.medicare.deposits.application.port.out.DepositSettingsRepository;
import com.medicare.deposits.application.port.out.QrPayloadGenerator;
import com.medicare.deposits.application.usecase.ManageAdminDeposits;
import com.medicare.deposits.application.usecase.ManageDepositSettings;
import com.medicare.deposits.application.usecase.ManagePatientDeposits;
import com.medicare.deposits.domain.DepositActor;
import com.medicare.deposits.domain.DepositFailure;
import com.medicare.deposits.domain.DepositOrder;
import com.medicare.deposits.domain.DepositSettings;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

class DepositUseCaseTests {
    private static final DepositActor PATIENT = new DepositActor(10L, Set.of("patient"));
    private static final DepositActor ADMIN = new DepositActor(1L, Set.of("admin"));
    private static final DepositActor DOCTOR = new DepositActor(2L, Set.of("doctor"));
    private static final long NOW = 1_800_000_000L;

    @Test
    void createsDefaultAndCustomDepositEnforcesIdempotencyAndTransitions() {
        var store = new InMemoryDepositStore();
        QrPayloadGenerator qr = (bin, acc, amt, text) -> "000201010212-" + bin + "-" + acc + "-" + amt + "-" + text;
        var patientUsecase = new ManagePatientDeposits(store, store, qr);
        var adminUsecase = new ManageAdminDeposits(store);
        var settingsUsecase = new ManageDepositSettings(store);

        // Admin cannot call patient create; patient cannot update settings
        assertThatThrownBy(() -> patientUsecase.createForAppointment(ADMIN, 100L, null, "req-key-0001", NOW))
                .isInstanceOf(DepositFailure.class).hasMessage("FORBIDDEN");
        assertThatThrownBy(() -> settingsUsecase.update(PATIENT, 150_000L, 20, "970436", "VCB", "12345678", "MEDICARE", NOW))
                .isInstanceOf(DepositFailure.class).hasMessage("FORBIDDEN");
        assertThatThrownBy(() -> adminUsecase.list(DOCTOR, null, "", 0, 20, NOW))
                .isInstanceOf(DepositFailure.class).hasMessage("FORBIDDEN");

        // Admin configures default deposit to 150,000 VND
        var cfg = settingsUsecase.update(ADMIN, 150_000L, 20, "970436", "Vietcombank", "1029384756", "PHONG KHAM MEDICARE", NOW);
        assertThat(cfg.defaultAmountMinor()).isEqualTo(150_000L);

        // Patient creates deposit omitting amount -> uses 150,000 VND
        var first = patientUsecase.createForAppointment(PATIENT, 100L, null, "req-key-0001", NOW);
        assertThat(first.created()).isTrue();
        assertThat(first.deposit().amountMinor()).isEqualTo(150_000L);
        assertThat(first.deposit().status()).isEqualTo("pending");
        assertThat(first.deposit().expiresAt()).isEqualTo(NOW + 20 * 60L);

        // Idempotent replay with same key and same amount returns existing
        var replay = patientUsecase.createForAppointment(PATIENT, 100L, 150_000L, "req-key-0001", NOW + 10);
        assertThat(replay.created()).isFalse();
        assertThat(replay.deposit().id()).isEqualTo(first.deposit().id());

        // Same key with different amount fails with IDEMPOTENCY_CONFLICT
        assertThatThrownBy(() -> patientUsecase.createForAppointment(PATIENT, 100L, 200_000L, "req-key-0001", NOW + 10))
                .isInstanceOf(DepositFailure.class).hasMessage("IDEMPOTENCY_CONFLICT");

        // Sandbox confirm transitions pending -> paid
        var paid = patientUsecase.confirmSandbox(PATIENT, first.deposit().id(), 0L, NOW + 60);
        assertThat(paid.status()).isEqualTo("paid");
        assertThat(paid.version()).isEqualTo(1L);

        // Cannot cancel paid deposit
        assertThatThrownBy(() -> patientUsecase.cancel(PATIENT, paid.id(), 1L, NOW + 70))
                .isInstanceOf(DepositFailure.class).hasMessage("INVALID_STATE");

        // Admin refunds paid deposit
        var refunded = adminUsecase.refund(ADMIN, paid.id(), 1L, "Patient cancelled >24h before visit", NOW + 120);
        assertThat(refunded.status()).isEqualTo("refunded");
        assertThat(refunded.refundReason()).contains("cancelled");
    }

    @Test
    void rejectsExpiredDepositPaymentAndAllowsCustomAmount() {
        var store = new InMemoryDepositStore();
        QrPayloadGenerator qr = (bin, acc, amt, text) -> "000201010212-" + amt + "-" + text;
        var patientUsecase = new ManagePatientDeposits(store, store, qr);

        var created = patientUsecase.createForAppointment(PATIENT, 100L, 250_000L, "req-custom-01", NOW);
        assertThat(created.deposit().amountMinor()).isEqualTo(250_000L);

        long afterExpiry = NOW + 16 * 60L;
        assertThatThrownBy(() -> patientUsecase.confirmSandbox(PATIENT, created.deposit().id(), 0L, afterExpiry))
                .isInstanceOf(DepositFailure.class).hasMessage("INVALID_STATE");
    }

    private static final class InMemoryDepositStore implements DepositRepository, DepositSettingsRepository {
        private DepositSettings settings = new DepositSettings(100_000L, "VND", 15, "970436", "Vietcombank", "1029384756", "PHONG KHAM MEDICARE", NOW);
        private final Map<Long, DepositOrder> items = new LinkedHashMap<>();
        private long seq = 1L;

        @Override public DepositSettings get() { return settings; }
        @Override public DepositSettings save(DepositSettings s, long actorUserId) { settings = s; return s; }

        @Override
        public void expireOverdue(long now) {
            items.replaceAll((k, d) -> "pending".equals(d.status()) && d.expiresAt() <= now
                    ? withStatus(d, "expired", d.providerReference(), d.refundReason(), d.paidAt(), d.refundedAt(), now) : d);
        }

        @Override
        public Optional<OwnedAppointment> findOwnedAppointment(long userId, long appointmentId) {
            if (userId == 10L && appointmentId == 100L) {
                return Optional.of(new OwnedAppointment(100L, "APT-100", 50L, "Nguyễn Văn An", "booked"));
            }
            return Optional.empty();
        }

        @Override
        public Optional<DepositOrder> findByPatientAndRequestKey(long patientId, String key) {
            return items.values().stream().filter(d -> d.patientId() == patientId && key.equals(d.requestKey())).findFirst();
        }

        @Override
        public Optional<DepositOrder> findActivePendingOrPaidForAppointment(long appointmentId) {
            return items.values().stream()
                    .filter(d -> d.appointmentId() == appointmentId && ("pending".equals(d.status()) || "paid".equals(d.status())))
                    .findFirst();
        }

        @Override
        public DepositOrder create(DepositOrder draft, long actorUserId) {
            long id = seq++;
            var saved = new DepositOrder(
                    id, draft.code(), draft.appointmentId(), draft.appointmentCode(), draft.patientId(), draft.patientName(),
                    draft.amountMinor(), draft.currency(), draft.status(), draft.provider(),
                    draft.bankBin(), draft.bankName(), draft.accountNumber(), draft.accountHolder(),
                    draft.transferContent(), draft.qrPayload(), draft.requestKey(), null, null,
                    0L, draft.expiresAt(), null, null, draft.createdAt(), draft.updatedAt()
            );
            items.put(id, saved);
            return saved;
        }

        @Override public Optional<DepositOrder> findOwned(long userId, long id) { return userId == 10L ? Optional.ofNullable(items.get(id)) : Optional.empty(); }
        @Override public Optional<DepositOrder> findById(long id) { return Optional.ofNullable(items.get(id)); }
        @Override public DepositPage listOwned(long userId, String status, int page, int size) { return new DepositPage(List.copyOf(items.values()), page, size, items.size()); }
        @Override public DepositPage listAll(String status, String q, int page, int size) { return new DepositPage(List.copyOf(items.values()), page, size, items.size()); }

        @Override
        public DepositOrder markPaid(long id, long version, String ref, String eventType, long actor, long now) {
            var d = items.get(id);
            if (d == null || d.version() != version) throw new DepositFailure("CONFLICT");
            var next = withStatus(d, "paid", ref, null, now, null, now);
            items.put(id, next);
            return next;
        }

        @Override
        public DepositOrder markCancelled(long id, long version, long actor, long now) {
            var d = items.get(id);
            if (d == null || d.version() != version) throw new DepositFailure("CONFLICT");
            var next = withStatus(d, "cancelled", d.providerReference(), null, d.paidAt(), null, now);
            items.put(id, next);
            return next;
        }

        @Override
        public DepositOrder markRefunded(long id, long version, String reason, long actor, long now) {
            var d = items.get(id);
            if (d == null || d.version() != version) throw new DepositFailure("CONFLICT");
            var next = withStatus(d, "refunded", d.providerReference(), reason, d.paidAt(), now, now);
            items.put(id, next);
            return next;
        }

        private static DepositOrder withStatus(DepositOrder d, String st, String ref, String reason, Long paidAt, Long refundedAt, long now) {
            return new DepositOrder(
                    d.id(), d.code(), d.appointmentId(), d.appointmentCode(), d.patientId(), d.patientName(),
                    d.amountMinor(), d.currency(), st, d.provider(),
                    d.bankBin(), d.bankName(), d.accountNumber(), d.accountHolder(),
                    d.transferContent(), d.qrPayload(), d.requestKey(), ref, reason,
                    d.version() + 1, d.expiresAt(), paidAt, refundedAt, d.createdAt(), now
            );
        }
    }
}
