import { request, type ClientIdentity } from './http'
import type { ResourceValue } from './resources'

export type Page<T> = { items: T[]; page: number; size: number; total: number }

export type Specialty = { id: number; code: string; name: string }
export type Doctor = { id: number; userId: number; email: string; fullName: string; phone?: string; status: string; licenseNumber: string; biography?: string; specialtyIds: number[]; clinicIds: number[] }
export type PatientAccount = { id: number; email: string; fullName: string; phone?: string; status: string; patientId?: number; patientCode?: string }

export function listAdminSpecialties(page = 0, size = 20, q = '') {
  return request<Page<Specialty>>(`/api/v1/admin/specialties?page=${page}&size=${size}&q=${encodeURIComponent(q)}`)
}

export function createSpecialty(payload: Pick<Specialty, 'code' | 'name'>) {
  return request<Specialty>('/api/v1/admin/specialties', { method: 'POST', body: JSON.stringify(payload) })
}

export function updateSpecialty(id: number, payload: Partial<Pick<Specialty, 'code' | 'name'>>) {
  return request<Specialty>(`/api/v1/admin/specialties/${id}`, { method: 'PATCH', body: JSON.stringify(payload) })
}

export function deleteSpecialty(id: number) {
  return request<void>(`/api/v1/admin/specialties/${id}`, { method: 'DELETE' })
}

export function listAdminDoctors(page = 0, size = 20, q = '') {
  return request<Page<Doctor>>(`/api/v1/admin/doctors?page=${page}&size=${size}&q=${encodeURIComponent(q)}`)
}

export function createDoctor(payload: ResourceValue) {
  return request<Doctor>('/api/v1/admin/doctors', { method: 'POST', body: JSON.stringify(payload) })
}

export function updateDoctor(id: number, payload: ResourceValue) {
  return request<Doctor>(`/api/v1/admin/doctors/${id}`, { method: 'PATCH', body: JSON.stringify(payload) })
}

export function updateDoctorStatus(id: number, status: string) {
  return request<Doctor>(`/api/v1/admin/doctors/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })
}

export function listAdminPatients(page = 0, size = 20, q = '') {
  return request<Page<PatientAccount>>(`/api/v1/admin/patients?page=${page}&size=${size}&q=${encodeURIComponent(q)}`)
}

export function updatePatientStatus(id: number, status: string) {
  return request<PatientAccount>(`/api/v1/admin/patients/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })
}

export type { ClientIdentity }
