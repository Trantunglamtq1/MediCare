import { request, type ClientIdentity } from './http'

export type Page<T> = { items: T[]; page: number; size: number; total: number }

export type AdminSpecialty = { id: number; code: string; name: string }

export type AdminDoctor = {
  id: number
  userId: number
  email: string
  fullName: string
  phone?: string | null
  status: string
  licenseNumber: string
  biography?: string | null
  specialtyIds: number[]
  clinicIds: number[]
}

export type AdminPatient = {
  id: number
  email: string
  fullName: string
  phone?: string | null
  status: string
  patientId?: number | null
  patientCode?: string | null
}

export type AdminClinic = {
  id: number
  code: string
  name: string
  address?: string | null
  phone?: string | null
  timezone: string
  active: boolean
}

export type AdminMedication = {
  id: number
  code: string
  name: string
  activeIngredient?: string | null
  strength?: string | null
  dosageForm?: string | null
  stockUnit: string
  active: boolean
}

// Specialties
export const listAdminSpecialties = (page = 0, size = 50) =>
  request<Page<AdminSpecialty>>(`/api/v1/admin/specialties?page=${page}&size=${size}`)
export const createSpecialty = (payload: Pick<AdminSpecialty, 'code' | 'name'>) =>
  request<AdminSpecialty>('/api/v1/admin/specialties', { method: 'POST', body: JSON.stringify(payload) })
export const updateSpecialty = (id: number, payload: Partial<Pick<AdminSpecialty, 'code' | 'name'>>) =>
  request<AdminSpecialty>(`/api/v1/admin/specialties/${id}`, { method: 'PATCH', body: JSON.stringify(payload) })
export const deleteSpecialty = (id: number) =>
  request<void>(`/api/v1/admin/specialties/${id}`, { method: 'DELETE' })

// Doctors
export const listAdminDoctors = (page = 0, size = 50, q = '', status?: string, specialtyId?: number) => {
  const params = new URLSearchParams({ page: String(page), size: String(size), q })
  if (status) params.set('status', status)
  if (specialtyId) params.set('specialtyId', String(specialtyId))
  return request<Page<AdminDoctor>>(`/api/v1/admin/doctors?${params}`)
}
export const getAdminDoctor = (id: number) => request<AdminDoctor>(`/api/v1/admin/doctors/${id}`)
export const createDoctor = (payload: {
  email: string
  fullName: string
  password: string
  phone?: string
  licenseNumber: string
  biography?: string
  specialtyIds: number[]
  clinicIds: number[]
}) => request<AdminDoctor>('/api/v1/admin/doctors', { method: 'POST', body: JSON.stringify(payload) })
export const updateDoctor = (
  id: number,
  payload: {
    fullName?: string
    phone?: string
    licenseNumber?: string
    biography?: string
    specialtyIds?: number[]
    clinicIds?: number[]
  },
) => request<AdminDoctor>(`/api/v1/admin/doctors/${id}`, { method: 'PATCH', body: JSON.stringify(payload) })
export const updateDoctorStatus = (id: number, status: 'active' | 'disabled') =>
  request<AdminDoctor>(`/api/v1/admin/doctors/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })

// Patients
export const listAdminPatients = (page = 0, size = 50, q = '', status?: string) => {
  const params = new URLSearchParams({ page: String(page), size: String(size), q })
  if (status) params.set('status', status)
  return request<Page<AdminPatient>>(`/api/v1/admin/patients?${params}`)
}
export const getAdminPatient = (accountId: number) => request<AdminPatient>(`/api/v1/admin/patients/${accountId}`)
export const updatePatientStatus = (accountId: number, status: 'active' | 'disabled') =>
  request<AdminPatient>(`/api/v1/admin/patients/${accountId}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })

// Clinics & Medications catalog setup
export const upsertAdminClinic = (payload: {
  code: string
  name: string
  address?: string
  phone?: string
  timezone?: string
}) => request<AdminClinic>('/api/v1/admin/clinics', { method: 'POST', body: JSON.stringify(payload) })

export const upsertAdminMedication = (payload: {
  code: string
  name: string
  activeIngredient?: string
  strength?: string
  dosageForm?: string
  stockUnit: string
}) => request<AdminMedication>('/api/v1/admin/medications', { method: 'POST', body: JSON.stringify(payload) })

export type { ClientIdentity }
