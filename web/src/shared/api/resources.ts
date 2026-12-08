import { request } from './http'

export type ResourceValue = Record<string, unknown>

const rangeQuery = (path: string) => {
  if (!path.includes('/doctor/work-shifts') && !path.includes('/doctor/appointments')) return path
  const now = Math.floor(Date.now() / 1000)
  const from = now - 30 * 86400
  const to = now + 90 * 86400
  return `${path}?from=${from}&to=${to}`
}

export async function loadResource(path: string): Promise<ResourceValue[]> {
  const response = await request<unknown>(rangeQuery(path))
  if (Array.isArray(response)) return response.filter(isRecord)
  if (isRecord(response) && Array.isArray(response.items)) return response.items.filter(isRecord)
  if (isRecord(response)) return [response]
  return []
}

export function updateProfile(payload: ResourceValue) {
  return request<ResourceValue>('/api/v1/me/profile', { method: 'PATCH', body: JSON.stringify(payload) })
}

export function markNotificationRead(id: number) {
  return request<ResourceValue>(`/api/v1/me/notifications/${id}/read`, { method: 'PATCH' })
}

export function getAppointmentReminderSettings() {
  return request<ResourceValue>('/api/v1/me/reminder-settings/appointments')
}

export function updateAppointmentReminderSettings(payload: ResourceValue) {
  return request<ResourceValue>('/api/v1/me/reminder-settings/appointments', { method: 'PUT', body: JSON.stringify(payload) })
}

export function listMedicationReminders(page = 0, size = 20) {
  return request<ResourceValue>(`/api/v1/me/medication-reminders?page=${page}&size=${size}`)
}

export function createMedicationReminder(payload: ResourceValue) {
  return request<ResourceValue>('/api/v1/me/medication-reminders', { method: 'POST', body: JSON.stringify(payload) })
}

export function updateMedicationReminder(id: number, payload: ResourceValue) {
  return request<ResourceValue>(`/api/v1/me/medication-reminders/${id}`, { method: 'PATCH', body: JSON.stringify(payload) })
}

export function stopMedicationReminder(id: number) {
  return request<ResourceValue>(`/api/v1/me/medication-reminders/${id}`, { method: 'DELETE' })
}

export function recordMedicationIntake(id: number, payload: ResourceValue) {
  return request<ResourceValue>(`/api/v1/me/medication-reminders/${id}/intakes`, { method: 'POST', body: JSON.stringify(payload) })
}

export function getNotificationPreferences() {
  return request<ResourceValue>('/api/v1/me/notification-preferences')
}

export function updateNotificationPreferences(payload: ResourceValue) {
  return request<ResourceValue>('/api/v1/me/notification-preferences', { method: 'PATCH', body: JSON.stringify(payload) })
}

function isRecord(value: unknown): value is ResourceValue {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}

export function displayValue(value: unknown): string {
  if (value === null || value === undefined || value === '') return '—'
  if (typeof value === 'boolean') return value ? 'Có' : 'Không'
  if (typeof value === 'object') return JSON.stringify(value)
  return String(value)
}

const aliases: Record<string, string[]> = {
  name: ['name', 'fullName', 'title', 'code'],
  email: ['email'],
  date: ['date', 'measuredAt', 'startsAt', 'createdAt', 'scheduledAt', 'sourceStartsAt', 'reminderAt'],
  time: ['time', 'startsAt', 'dueAt', 'scheduledAt', 'reminderAt', 'localTime'],
  doctor: ['doctor', 'doctorName', 'doctorId'],
  patient: ['patient', 'patientName', 'patientId'],
  clinic: ['clinic', 'clinicName', 'clinicId'],
  specialty: ['specialty', 'specialtyName', 'specialtyId'],
  title: ['title', 'name', 'code', 'reason', 'chiefComplaint', 'medicationName', 'doseText'],
  detail: ['detail', 'description', 'instructions', 'reason', 'notes', 'diagnosisNotes', 'doseText'],
  status: ['status', 'state', 'visible'],
  updated: ['updatedAt', 'updated', 'createdAt'],
}

export function cellValue(row: ResourceValue, key: string): string {
  const candidates = aliases[key] ?? [key]
  const found = candidates.find((candidate) => row[candidate] !== undefined)
  return displayValue(found ? row[found] : row[key])
}
