import { request, type ClientIdentity } from './http'
import type { ResourceValue } from './resources'

export type Page<T> = { items: T[]; page: number; size: number; total: number }
export type Availability = { id: number; clinicId: number; doctorId: number; doctorName: string; startsAt: number; endsAt: number }
export type Appointment = { id: number; code: string; patientId: number; shiftId: number; clinicId: number; doctorId: number; startsAt: number; endsAt: number; status: string; reason?: string; version: number }

const unixNow = () => Math.floor(Date.now() / 1000)

export function listPublicSpecialties(q = '') { return request<Page<ResourceValue>>(`/api/v1/specialties?page=0&size=50&q=${encodeURIComponent(q)}`) }
export function listClinics(q = '') { return request<Page<ResourceValue>>(`/api/v1/clinics?page=0&size=50&q=${encodeURIComponent(q)}`) }
export function listPublicDoctors(q = '', specialtyId?: number, clinicId?: number) {
  const params = new URLSearchParams({ page: '0', size: '50', q })
  if (specialtyId) params.set('specialtyId', String(specialtyId))
  if (clinicId) params.set('clinicId', String(clinicId))
  return request<Page<ResourceValue>>(`/api/v1/doctors?${params}`)
}
export function listAvailability(doctorId: number, from = unixNow() - 86400, to = unixNow() + 90 * 86400) {
  return request<Availability[]>(`/api/v1/doctors/${doctorId}/availability?from=${from}&to=${to}`)
}

export function bookAppointment(payload: { shiftId: number; startsAt: number; endsAt: number; reason?: string }) {
  return request<Appointment>('/api/v1/me/appointments', { method: 'POST', headers: { 'Idempotency-Key': crypto.randomUUID() }, body: JSON.stringify(payload) })
}
export function listAppointments(page = 0, size = 20) { return request<Appointment[]>(`/api/v1/me/appointments?page=${page}&size=${size}`) }
export function cancelAppointment(id: number, version: number) { return request<Appointment>(`/api/v1/me/appointments/${id}/cancel`, { method: 'POST', body: JSON.stringify({ version, shiftId: 0, newStartsAt: 0, newEndsAt: 0 }) }) }
export function rescheduleAppointment(id: number, payload: { version: number; shiftId: number; newStartsAt: number; newEndsAt: number }) { return request<Appointment>(`/api/v1/me/appointments/${id}/reschedule`, { method: 'PATCH', body: JSON.stringify(payload) }) }

export function listWorkShifts(from = unixNow() - 30 * 86400, to = unixNow() + 90 * 86400) { return request<ResourceValue[]>(`/api/v1/doctor/work-shifts?from=${from}&to=${to}`) }
export function createWorkShift(payload: { clinicId: number; startsAt: number; endsAt: number }) { return request<ResourceValue>('/api/v1/doctor/work-shifts', { method: 'POST', body: JSON.stringify(payload) }) }
export function updateWorkShift(id: number, payload: { startsAt: number; endsAt: number }) { return request<ResourceValue>(`/api/v1/doctor/work-shifts/${id}`, { method: 'PATCH', body: JSON.stringify(payload) }) }
export function deleteWorkShift(id: number) { return request<void>(`/api/v1/doctor/work-shifts/${id}`, { method: 'DELETE' }) }
export function listDoctorAppointments(from = unixNow() - 30 * 86400, to = unixNow() + 90 * 86400, status?: string) { return request<Appointment[]>(`/api/v1/doctor/appointments?from=${from}&to=${to}${status ? `&status=${encodeURIComponent(status)}` : ''}`) }
export function confirmDoctorAppointment(id: number, version: number) { return request<Appointment>(`/api/v1/doctor/appointments/${id}/confirm`, { method: 'POST', body: JSON.stringify({ version, reason: '' }) }) }
export function rejectDoctorAppointment(id: number, version: number, reason: string) { return request<Appointment>(`/api/v1/doctor/appointments/${id}/reject`, { method: 'POST', body: JSON.stringify({ version, reason }) }) }

export function listMedicalHistory(patientId: number) { return request<ResourceValue[]>(`/api/v1/doctor/patients/${patientId}/medical-history`) }
export function getMedicalRecord(appointmentId: number) { return request<ResourceValue>(`/api/v1/doctor/appointments/${appointmentId}/medical-record`) }
export function createMedicalRecord(appointmentId: number, payload: ResourceValue) { return request<ResourceValue>(`/api/v1/doctor/appointments/${appointmentId}/medical-record`, { method: 'POST', body: JSON.stringify(payload) }) }
export function updateMedicalRecord(id: number, payload: ResourceValue) { return request<ResourceValue>(`/api/v1/doctor/medical-records/${id}`, { method: 'PATCH', body: JSON.stringify(payload) }) }
export function completeMedicalRecord(id: number, version: number) { return request<ResourceValue>(`/api/v1/doctor/medical-records/${id}/complete`, { method: 'POST', body: JSON.stringify({ version }) }) }
export function listMedications(q = '') { return request<ResourceValue[]>(`/api/v1/medications?q=${encodeURIComponent(q)}&limit=50&offset=0`) }
export function createPrescription(recordId: number, payload: ResourceValue) { return request<ResourceValue>(`/api/v1/doctor/medical-records/${recordId}/prescriptions`, { method: 'POST', body: JSON.stringify(payload) }) }
export function updatePrescription(id: number, payload: ResourceValue) { return request<ResourceValue>(`/api/v1/doctor/prescriptions/${id}`, { method: 'PATCH', body: JSON.stringify(payload) }) }
export function cancelPrescription(id: number, version: number, reason: string) { return request<ResourceValue>(`/api/v1/doctor/prescriptions/${id}/cancel`, { method: 'POST', body: JSON.stringify({ version, reason }) }) }
export function createFollowUp(recordId: number, payload: ResourceValue) { return request<ResourceValue>(`/api/v1/doctor/medical-records/${recordId}/follow-ups`, { method: 'POST', body: JSON.stringify(payload) }) }
export function listDoctorFollowUps() { return request<ResourceValue[]>('/api/v1/doctor/follow-ups') }
export function listPatientFollowUps() { return request<ResourceValue[]>('/api/v1/me/follow-ups') }

export type { ClientIdentity }
