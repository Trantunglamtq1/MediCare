package com.medicare.android.core.network

data class ClientIdentity(
    val id: Long,
    val email: String,
    val fullName: String,
    val roles: Set<String>,
) {
    val isPatientOnly: Boolean get() = roles.size == 1 && roles.contains("patient")
}

data class PatientProfileDto(
    val accountId: Long,
    val patientId: Long,
    val patientCode: String,
    val email: String,
    val fullName: String,
    val birthDate: String?,
    val sex: String?,
    val phone: String?,
    val address: String?,
)

data class SpecialtyDto(
    val id: Long,
    val code: String,
    val name: String,
)

data class ClinicDto(
    val id: Long,
    val code: String,
    val name: String,
    val address: String?,
    val timezone: String,
)

data class PublicDoctorDto(
    val id: Long,
    val fullName: String,
    val licenseNumber: String,
    val biography: String?,
    val specialtyIds: List<Long>,
    val clinicIds: List<Long>,
)

data class AvailabilitySlotDto(
    val id: Long,
    val clinicId: Long,
    val doctorId: Long,
    val doctorName: String,
    val startsAt: Long,
    val endsAt: Long,
)

data class AppointmentDto(
    val id: Long,
    val code: String,
    val patientId: Long,
    val shiftId: Long,
    val clinicId: Long,
    val doctorId: Long,
    val startsAt: Long,
    val endsAt: Long,
    val status: String,
    val reason: String?,
    val version: Long,
)

data class VisitDto(
    val id: Long,
    val code: String,
    val encounterId: Long,
    val doctorId: Long,
    val doctorName: String,
    val clinicId: Long,
    val clinicName: String,
    val startsAt: Long,
    val endsAt: Long,
    val status: String,
    val recordStatus: String?,
)

data class MedicalRecordDto(
    val id: Long,
    val appointmentId: Long,
    val doctorId: Long,
    val status: String,
    val chiefComplaint: String,
    val examinationNotes: String?,
    val treatmentNotes: String?,
    val diagnosisNotes: String?,
    val observationsNotes: String?,
    val createdAt: Long,
)

data class PrescriptionItemDto(
    val id: Long,
    val medicationId: Long,
    val medicationCode: String,
    val medicationName: String,
    val doseText: String,
    val route: String?,
    val frequencyText: String?,
    val durationDays: Int,
    val quantity: Long,
    val instructions: String?,
)

data class PrescriptionDto(
    val id: Long,
    val code: String,
    val encounterId: Long,
    val status: String,
    val notes: String?,
    val createdAt: Long,
    val items: List<PrescriptionItemDto>,
)

data class FollowUpOrderDto(
    val id: Long,
    val code: String,
    val encounterId: Long,
    val patientId: Long,
    val doctorId: Long,
    val startsAt: Long,
    val endsAt: Long,
    val notes: String?,
    val createdAt: Long,
)

data class HealthMetricDto(
    val id: Long,
    val metricType: String,
    val valuePrimary: String,
    val valueSecondary: String?,
    val unit: String,
    val measuredAt: Long,
    val note: String?,
    val version: Long,
    val visible: Boolean,
)

data class AppointmentReminderSettingsDto(
    val enabled: Boolean,
    val timezone: String,
    val leadMinutes: Int,
    val updatedAt: Long,
)

data class AppointmentReminderDto(
    val id: Long,
    val sourceType: String,
    val sourceId: Long,
    val sourceStartsAt: Long,
    val reminderAt: Long,
    val timezone: String,
    val leadMinutes: Int,
    val status: String,
    val notificationId: Long?,
)

data class ReminderTimeDto(
    val localTime: String,
    val weekdaysMask: Int,
)

data class MedicationReminderPlanDto(
    val id: Long,
    val medicationId: Long,
    val prescriptionItemId: Long?,
    val medicationCode: String,
    val medicationName: String,
    val doseText: String,
    val startsOn: String,
    val endsOn: String?,
    val timezone: String,
    val status: String,
    val times: List<ReminderTimeDto>,
)

data class MedicationIntakeDto(
    val id: Long,
    val planId: Long,
    val scheduledAt: Long,
    val status: String,
    val takenAt: Long?,
    val doseSnapshot: String,
    val recordedBy: Long,
    val createdAt: Long,
)

data class NotificationDto(
    val id: Long,
    val kind: String,
    val channel: String,
    val title: String,
    val body: String,
    val status: String,
    val attempts: Int,
    val scheduledAt: Long,
    val sentAt: Long?,
    val readAt: Long?,
    val createdAt: Long,
)

data class NotificationPreferencesDto(
    val inAppEnabled: Boolean,
    val pushEnabled: Boolean,
    val emailEnabled: Boolean,
    val smsEnabled: Boolean,
    val updatedAt: Long,
)

data class NotificationDeviceDto(
    val id: Long,
    val platform: String,
    val active: Boolean,
    val createdAt: Long,
    val lastSeenAt: Long,
)

data class DepositSettingsDto(
    val defaultAmountMinor: Long,
    val currency: String,
    val expiryMinutes: Int,
    val bankBin: String,
    val bankName: String,
    val accountNumber: String,
    val accountHolder: String,
    val updatedAt: Long,
)

data class DepositDto(
    val id: Long,
    val code: String,
    val appointmentId: Long,
    val appointmentCode: String,
    val patientId: Long,
    val patientName: String,
    val amountMinor: Long,
    val currency: String,
    val status: String,
    val provider: String,
    val bankBin: String,
    val bankName: String,
    val accountNumber: String,
    val accountHolder: String,
    val transferContent: String,
    val qrPayload: String,
    val providerReference: String?,
    val refundReason: String?,
    val version: Long,
    val expiresAt: Long,
    val paidAt: Long?,
    val refundedAt: Long?,
    val createdAt: Long,
)
