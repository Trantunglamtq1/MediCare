import { request } from './http'

export type Page<T> = { items: T[]; page: number; size: number; total: number }

export type DepositSettings = {
  defaultAmountMinor: number
  currency: string
  expiryMinutes: number
  bankBin: string
  bankName: string
  accountNumber: string
  accountHolder: string
  updatedAt: number
}

export type DepositOrder = {
  id: number
  code: string
  appointmentId: number
  appointmentCode: string
  patientId: number
  patientName: string
  amountMinor: number
  currency: string
  status: string
  provider: string
  bankBin: string
  bankName: string
  accountNumber: string
  accountHolder: string
  transferContent: string
  qrPayload: string
  providerReference?: string | null
  refundReason?: string | null
  version: number
  expiresAt: number
  paidAt?: number | null
  refundedAt?: number | null
  createdAt: number
}

// Patient APIs
export const getPatientDepositSettings = () => request<DepositSettings>('/api/v1/me/deposit-settings')

export const createAppointmentDeposit = (appointmentId: number, amountMinor?: number) =>
  request<DepositOrder>(`/api/v1/me/appointments/${appointmentId}/deposit`, {
    method: 'POST',
    headers: { 'Idempotency-Key': `dep-${crypto.randomUUID()}` },
    body: JSON.stringify(amountMinor ? { amountMinor } : {}),
  })

export const listPatientDeposits = (status?: string) => {
  const params = new URLSearchParams({ page: '0', size: '50' })
  if (status) params.set('status', status)
  return request<Page<DepositOrder>>(`/api/v1/me/deposits?${params}`)
}

export const getPatientDeposit = (id: number) => request<DepositOrder>(`/api/v1/me/deposits/${id}`)

export const confirmPatientDepositSandbox = (id: number, version: number) =>
  request<DepositOrder>(`/api/v1/me/deposits/${id}/confirm-sandbox`, {
    method: 'POST',
    body: JSON.stringify({ version }),
  })

export const cancelPatientDeposit = (id: number, version: number) =>
  request<DepositOrder>(`/api/v1/me/deposits/${id}/cancel`, {
    method: 'POST',
    body: JSON.stringify({ version }),
  })

// Admin APIs
export const getAdminDepositSettings = () => request<DepositSettings>('/api/v1/admin/deposit-settings')

export const updateAdminDepositSettings = (payload: Omit<DepositSettings, 'currency' | 'updatedAt'>) =>
  request<DepositSettings>('/api/v1/admin/deposit-settings', {
    method: 'PUT',
    body: JSON.stringify(payload),
  })

export const listAdminDeposits = (status?: string, q = '') => {
  const params = new URLSearchParams({ page: '0', size: '50', q })
  if (status) params.set('status', status)
  return request<Page<DepositOrder>>(`/api/v1/admin/deposits?${params}`)
}

export const confirmAdminDeposit = (id: number, version: number, providerReference?: string) =>
  request<DepositOrder>(`/api/v1/admin/deposits/${id}/confirm`, {
    method: 'POST',
    body: JSON.stringify({ version, providerReference: providerReference || null }),
  })

export const refundAdminDeposit = (id: number, version: number, reason: string) =>
  request<DepositOrder>(`/api/v1/admin/deposits/${id}/refund`, {
    method: 'POST',
    body: JSON.stringify({ version, reason }),
  })
