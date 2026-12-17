import { request } from './http'
import type { FollowUpOrder, PrescriptionItem } from './patient'

export type WorkShift = {
  id: number
  assignmentId: number
  clinicId: number
  clinicName: string
  startsAt: number
  endsAt: number
  status: string
}

export type DoctorAppointment = {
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

export type DoctorMedicalRecord = {
  id: number
  appointmentId: number
  patientId: number
  doctorId: number
  status: string
  version: number
  chiefComplaint: string
  examinationNotes?: string | null
  treatmentNotes?: string | null
  diagnosisNotes?: string | null
  observationsNotes?: string | null
}

export type CatalogMedication = {
  id: number
  code: string
  name: string
  activeIngredient?: string | null
  strength?: string | null
  dosageForm?: string | null
  stockUnit: string
}

export type DoctorPrescriptionItemInput = {
  medicationId: number
  doseText: string
  route: string
  frequencyText: string
  durationDays: number
  quantity: number
  instructions: string
}

export type DoctorPrescription = {
  id: number
  code: string
  encounterId: number
  patientId: number
  status: string
  version: number
  notes?: string | null
  items: PrescriptionItem[]
}

const unixNow = () => Math.floor(Date.now() / 1000)

// Work shifts
export const listDoctorWorkShifts = (from = unixNow() - 30 * 86400, to = unixNow() + 180 * 86400) =>
  request<WorkShift[]>(`/api/v1/doctor/work-shifts?from=${from}&to=${to}`)
export const createDoctorWorkShift = (payload: { clinicId: number; startsAt: number; endsAt: number }) =>
  request<WorkShift>('/api/v1/doctor/work-shifts', { method: 'POST', body: JSON.stringify(payload) })
export const updateDoctorWorkShift = (id: number, payload: { clinicId: number; startsAt: number; endsAt: number }) =>
  request<WorkShift>(`/api/v1/doctor/work-shifts/${id}`, { method: 'PATCH', body: JSON.stringify(payload) })
export const deleteDoctorWorkShift = (id: number) =>
  request<void>(`/api/v1/doctor/work-shifts/${id}`, { method: 'DELETE' })

// Appointments review
export const listDoctorAppointments = (
  from = unixNow() - 30 * 86400,
  to = unixNow() + 180 * 86400,
  status?: string,
) => {
  const params = new URLSearchParams({ from: String(from), to: String(to) })
  if (status) params.set('status', status)
  return request<DoctorAppointment[]>(`/api/v1/doctor/appointments?${params}`)
}
export const getDoctorAppointment = (id: number) => request<DoctorAppointment>(`/api/v1/doctor/appointments/${id}`)
export const confirmDoctorAppointment = (id: number, version: number) =>
  request<DoctorAppointment>(`/api/v1/doctor/appointments/${id}/confirm`, {
    method: 'POST',
    body: JSON.stringify({ version, reason: '' }),
  })
export const rejectDoctorAppointment = (id: number, version: number, reason: string) =>
  request<DoctorAppointment>(`/api/v1/doctor/appointments/${id}/reject`, {
    method: 'POST',
    body: JSON.stringify({ version, reason }),
  })

// Medical records & history
export const listPatientMedicalHistory = (patientId: number) =>
  request<DoctorMedicalRecord[]>(`/api/v1/doctor/patients/${patientId}/medical-history`)
export const getAppointmentMedicalRecord = (appointmentId: number) =>
  request<DoctorMedicalRecord>(`/api/v1/doctor/appointments/${appointmentId}/medical-record`)
export const createMedicalRecord = (
  appointmentId: number,
  payload: {
    chiefComplaint: string
    examinationNotes: string
    treatmentNotes: string
    diagnosisNotes: string
    observationsNotes: string
    version: number
  },
) =>
  request<DoctorMedicalRecord>(`/api/v1/doctor/appointments/${appointmentId}/medical-record`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
export const updateMedicalRecord = (
  id: number,
  payload: {
    chiefComplaint: string
    examinationNotes: string
    treatmentNotes: string
    diagnosisNotes: string
    observationsNotes: string
    version: number
  },
) =>
  request<DoctorMedicalRecord>(`/api/v1/doctor/medical-records/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  })
export const completeMedicalRecord = (id: number, version: number) =>
  request<DoctorMedicalRecord>(`/api/v1/doctor/medical-records/${id}/complete`, {
    method: 'POST',
    body: JSON.stringify({ version }),
  })

// Medications & Prescriptions
export const listCatalogMedications = (q = '') =>
  request<CatalogMedication[]>(`/api/v1/medications?q=${encodeURIComponent(q)}&limit=50&offset=0`)
export const createDoctorPrescription = (
  recordId: number,
  payload: { notes: string; items: DoctorPrescriptionItemInput[]; version: number },
) =>
  request<DoctorPrescription>(`/api/v1/doctor/medical-records/${recordId}/prescriptions`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
export const getDoctorPrescription = (id: number) => request<DoctorPrescription>(`/api/v1/doctor/prescriptions/${id}`)
export const updateDoctorPrescription = (
  id: number,
  payload: { notes: string; items: DoctorPrescriptionItemInput[]; version: number },
) =>
  request<DoctorPrescription>(`/api/v1/doctor/prescriptions/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  })
export const cancelDoctorPrescription = (id: number, version: number, reason: string) =>
  request<DoctorPrescription>(`/api/v1/doctor/prescriptions/${id}/cancel`, {
    method: 'POST',
    body: JSON.stringify({ version, reason }),
  })

// Follow-ups
export const listDoctorFollowUps = () => request<FollowUpOrder[]>('/api/v1/doctor/follow-ups?limit=50&offset=0')
export const createDoctorFollowUp = (recordId: number, payload: { startsAt: number; endsAt: number; notes: string }) =>
  request<FollowUpOrder>(`/api/v1/doctor/medical-records/${recordId}/follow-ups`, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
