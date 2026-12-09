import { request } from './http'

export type Page<T> = { items: T[]; page: number; size: number; total: number }

export type PatientProfile = {
  accountId: number
  patientId: number
  patientCode: string
  email: string
  fullName: string
  birthDate?: string | null
  sex?: string | null
  phone?: string | null
  address?: string | null
}

export type PublicSpecialty = { id: number; code: string; name: string }
export type PublicClinic = { id: number; code: string; name: string; address?: string | null; timezone: string }
export type PublicDoctor = {
  id: number
  fullName: string
  licenseNumber: string
  biography?: string | null
  specialtyIds: number[]
  clinicIds: number[]
}

export type AvailabilitySlot = {
  id: number
  clinicId: number
  doctorId: number
  doctorName: string
  startsAt: number
  endsAt: number
}

export type PatientAppointment = {
  id: number
  code: string
  patientId: number
  shiftId: number
  clinicId: number
  doctorId: number
  startsAt: number
  endsAt: number
  status: string
  reason?: string | null
  version: number
}

export type PatientVisit = {
  id: number
  code: string
  encounterId: number
  doctorId: number
  doctorName: string
  clinicId: number
  clinicName: string
  startsAt: number
  endsAt: number
  status: string
  recordStatus?: string | null
}

export type PatientMedicalRecord = {
  id: number
  appointmentId: number
  doctorId: number
  status: string
  chiefComplaint: string
  examinationNotes?: string | null
  treatmentNotes?: string | null
  diagnosisNotes?: string | null
  observationsNotes?: string | null
  createdAt: number
}

export type PrescriptionItem = {
  id: number
  medicationId: number
  medicationCode: string
  medicationName: string
  doseText: string
  route?: string | null
  frequencyText?: string | null
  durationDays: number
  quantity: number
  instructions?: string | null
}

export type PatientPrescription = {
  id: number
  code: string
  encounterId: number
  status: string
  notes?: string | null
  createdAt: number
  items: PrescriptionItem[]
}

export type FollowUpOrder = {
  id: number
  code: string
  encounterId: number
  patientId: number
  doctorId: number
  startsAt: number
  endsAt: number
  notes?: string | null
  createdAt: number
}

export type AppointmentReminderSettings = {
  enabled: boolean
  timezone: string
  leadMinutes: number
  updatedAt: number
}

export type AppointmentReminder = {
  id: number
  sourceType: string
  sourceId: number
  sourceStartsAt: number
  reminderAt: number
  timezone: string
  leadMinutes: number
  status: string
  notificationId?: number | null
}

export type ReminderTime = { localTime: string; weekdaysMask: number }

export type MedicationReminderPlan = {
  id: number
  medicationId: number
  prescriptionItemId?: number | null
  medicationCode: string
  medicationName: string
  doseText: string
  startsOn: string
  endsOn?: string | null
  timezone: string
  status: string
  times: ReminderTime[]
}

export type MedicationIntake = {
  id: number
  planId: number
  scheduledAt: number
  status: string
  takenAt?: number | null
  doseSnapshot: string
  recordedBy: number
  createdAt: number
}

export type NotificationItem = {
  id: number
  kind: string
  channel: string
  title: string
  body: string
  status: string
  attempts: number
  scheduledAt: number
  sentAt?: number | null
  readAt?: number | null
  createdAt: number
}

export type NotificationPreferences = {
  inAppEnabled: boolean
  pushEnabled: boolean
  emailEnabled: boolean
  smsEnabled: boolean
  updatedAt: number
}

export type NotificationDevice = {
  id: number
  platform: string
  active: boolean
  createdAt: number
  lastSeenAt: number
}

const unixNow = () => Math.floor(Date.now() / 1000)

// Profile
export const getOwnProfile = () => request<PatientProfile>('/api/v1/me/profile')
export const updateOwnProfile = (payload: Partial<Pick<PatientProfile, 'fullName' | 'birthDate' | 'sex' | 'phone' | 'address'>>) =>
  request<PatientProfile>('/api/v1/me/profile', { method: 'PATCH', body: JSON.stringify(payload) })

// Discovery
export const listPublicSpecialties = (q = '') =>
  request<Page<PublicSpecialty>>(`/api/v1/specialties?page=0&size=50&q=${encodeURIComponent(q)}`)
export const listPublicClinics = (q = '') =>
  request<Page<PublicClinic>>(`/api/v1/clinics?page=0&size=50&q=${encodeURIComponent(q)}`)
export const listPublicDoctors = (q = '', specialtyId?: number, clinicId?: number) => {
  const params = new URLSearchParams({ page: '0', size: '50', q })
  if (specialtyId) params.set('specialtyId', String(specialtyId))
  if (clinicId) params.set('clinicId', String(clinicId))
  return request<Page<PublicDoctor>>(`/api/v1/doctors?${params}`)
}
export const getPublicDoctor = (id: number) => request<PublicDoctor>(`/api/v1/doctors/${id}`)

// Booking & Appointments
export const listDoctorAvailability = (doctorId: number, from = unixNow(), to = unixNow() + 180 * 86400) =>
  request<AvailabilitySlot[]>(`/api/v1/doctors/${doctorId}/availability?from=${from}&to=${to}`)
export const bookAppointment = (payload: { shiftId: number; startsAt: number; endsAt: number; reason?: string }) =>
  request<PatientAppointment>('/api/v1/me/appointments', {
    method: 'POST',
    headers: { 'Idempotency-Key': crypto.randomUUID() },
    body: JSON.stringify(payload),
  })
export const listPatientAppointments = (page = 0, size = 50) =>
  request<PatientAppointment[]>(`/api/v1/me/appointments?page=${page}&size=${size}`)
export const getPatientAppointment = (id: number) => request<PatientAppointment>(`/api/v1/me/appointments/${id}`)
export const cancelPatientAppointment = (id: number, version: number) =>
  request<PatientAppointment>(`/api/v1/me/appointments/${id}/cancel`, {
    method: 'POST',
    body: JSON.stringify({ version, shiftId: 0, newStartsAt: 0, newEndsAt: 0 }),
  })
export const reschedulePatientAppointment = (
  id: number,
  payload: { version: number; shiftId: number; newStartsAt: number; newEndsAt: number },
) =>
  request<PatientAppointment>(`/api/v1/me/appointments/${id}/reschedule`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  })

// Visits & Results & Follow-Ups
export const listPatientVisits = (status?: string) => {
  const params = new URLSearchParams({ page: '0', size: '50' })
  if (status) params.set('status', status)
  return request<Page<PatientVisit>>(`/api/v1/me/visits?${params}`)
}
export const getPatientVisit = (id: number) => request<PatientVisit>(`/api/v1/me/visits/${id}`)
export const listPatientMedicalRecords = () => request<Page<PatientMedicalRecord>>('/api/v1/me/medical-records?page=0&size=50')
export const getPatientMedicalRecord = (id: number) => request<PatientMedicalRecord>(`/api/v1/me/medical-records/${id}`)
export const listPatientPrescriptions = () => request<Page<PatientPrescription>>('/api/v1/me/prescriptions?page=0&size=50')
export const getPatientPrescription = (id: number) => request<PatientPrescription>(`/api/v1/me/prescriptions/${id}`)
export const listPatientFollowUps = () => request<FollowUpOrder[]>('/api/v1/me/follow-ups?limit=50&offset=0')

// Appointment Reminders
export const getAppointmentReminderSettings = () =>
  request<AppointmentReminderSettings>('/api/v1/me/reminder-settings/appointments')
export const updateAppointmentReminderSettings = (payload: { enabled: boolean; timezone: string; leadMinutes: number }) =>
  request<AppointmentReminderSettings>('/api/v1/me/reminder-settings/appointments', {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
export const listAppointmentReminders = () =>
  request<Page<AppointmentReminder>>('/api/v1/me/appointment-reminders?page=0&size=50')

// Medication Reminders
export const listMedicationReminders = () =>
  request<Page<MedicationReminderPlan>>('/api/v1/me/medication-reminders?page=0&size=50')
export const createMedicationReminder = (payload: {
  medicationId: number
  prescriptionItemId?: number | null
  doseText: string
  startsOn: string
  endsOn?: string | null
  timezone: string
  times: ReminderTime[]
}) =>
  request<MedicationReminderPlan>('/api/v1/me/medication-reminders', {
    method: 'POST',
    body: JSON.stringify(payload),
  })
export const updateMedicationReminder = (
  id: number,
  payload: { startsOn?: string; endsOn?: string | null; timezone?: string; times?: ReminderTime[]; status?: string },
) =>
  request<MedicationReminderPlan>(`/api/v1/me/medication-reminders/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  })
export const stopMedicationReminder = (id: number) =>
  request<MedicationReminderPlan>(`/api/v1/me/medication-reminders/${id}`, { method: 'DELETE' })
export const recordMedicationIntake = (id: number, payload: { scheduledAt: number; status: 'taken' | 'skipped' }) =>
  request<MedicationIntake>(`/api/v1/me/medication-reminders/${id}/intakes`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
export const listMedicationIntakes = (id: number) =>
  request<Page<MedicationIntake>>(`/api/v1/me/medication-reminders/${id}/intakes?page=0&size=50`)

// Notifications & Devices
export const listNotifications = () => request<Page<NotificationItem>>('/api/v1/me/notifications?page=0&size=50')
export const markNotificationRead = (id: number) =>
  request<NotificationItem>(`/api/v1/me/notifications/${id}/read`, { method: 'PATCH' })
export const getNotificationPreferences = () => request<NotificationPreferences>('/api/v1/me/notification-preferences')
export const updateNotificationPreferences = (payload: Omit<NotificationPreferences, 'updatedAt'>) =>
  request<NotificationPreferences>('/api/v1/me/notification-preferences', {
    method: 'PATCH',
    body: JSON.stringify(payload),
  })
export const registerNotificationDevice = (payload: { platform: string; token: string }) =>
  request<NotificationDevice>('/api/v1/me/devices', { method: 'POST', body: JSON.stringify(payload) })
export const revokeNotificationDevice = (id: number) =>
  request<void>(`/api/v1/me/devices/${id}`, { method: 'DELETE' })
