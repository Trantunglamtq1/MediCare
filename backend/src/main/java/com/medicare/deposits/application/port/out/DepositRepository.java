package com.medicare.deposits.application.port.out;

import com.medicare.deposits.application.model.DepositPage;
import com.medicare.deposits.domain.DepositOrder;

import java.util.Optional;

public interface DepositRepository {
    record OwnedAppointment(long appointmentId, String appointmentCode, long patientId, String patientName, String status) {}

    void expireOverdue(long nowEpochSeconds);

    Optional<OwnedAppointment> findOwnedAppointment(long userId, long appointmentId);

    Optional<DepositOrder> findByPatientAndRequestKey(long patientId, String requestKey);

    Optional<DepositOrder> findActivePendingOrPaidForAppointment(long appointmentId);

    DepositOrder create(DepositOrder draft, long actorUserId);

    Optional<DepositOrder> findOwned(long userId, long depositId);

    Optional<DepositOrder> findById(long depositId);

    DepositPage listOwned(long userId, String status, int page, int size);

    DepositPage listAll(String status, String query, int page, int size);

    DepositOrder markPaid(long depositId, long expectedVersion, String providerReference, String eventType, long actorUserId, long nowEpochSeconds);

    DepositOrder markCancelled(long depositId, long expectedVersion, long actorUserId, long nowEpochSeconds);

    DepositOrder markRefunded(long depositId, long expectedVersion, String reason, long actorUserId, long nowEpochSeconds);
}
