const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? ''
const SESSION_KEY = 'medicare.client.session'

export type ClientIdentity = {
  id: number
  email: string
  fullName: string
  roles: string[]
}

export type ClientSession = ClientIdentity & { token: string; expiresAt: string }

let accessToken: string | null = null
let unauthorizedHandler: (() => void) | null = null

export class ApiError extends Error {
  constructor(public readonly status: number, message: string, public readonly code?: string) {
    super(message)
    this.name = 'ApiError'
  }
}

export function setAccessToken(token: string | null) {
  accessToken = token
}

export function getSession(): ClientSession | null {
  if (accessToken) {
    try {
      const raw = sessionStorage.getItem(SESSION_KEY)
      return raw ? JSON.parse(raw) as ClientSession : null
    } catch {
      return null
    }
  }
  try {
    const raw = sessionStorage.getItem(SESSION_KEY)
    if (!raw) return null
    const session = JSON.parse(raw) as ClientSession
    if (!session.token || !session.expiresAt || Date.parse(session.expiresAt) <= Date.now()) {
      clearSession()
      return null
    }
    accessToken = session.token
    return session
  } catch {
    clearSession()
    return null
  }
}

export function saveSession(session: ClientSession) {
  accessToken = session.token
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(session))
  window.dispatchEvent(new Event('medicare-auth-changed'))
}

export function clearSession() {
  accessToken = null
  sessionStorage.removeItem(SESSION_KEY)
  sessionStorage.removeItem('medicare.registered.devices')
  window.dispatchEvent(new Event('medicare-auth-changed'))
}

export function onUnauthorized(handler: (() => void) | null) {
  unauthorizedHandler = handler
}

const errorMessages: Record<string, string> = {
  INVALID_CREDENTIALS: 'Email hoặc mật khẩu không đúng.',
  EMAIL_CONFLICT: 'Email này đã được đăng ký.',
  LOGIN_LIMITED: 'Bạn đã đăng nhập sai quá nhiều lần. Vui lòng thử lại sau.',
  UNAUTHORIZED: 'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
  FORBIDDEN: 'Bạn không có quyền thực hiện thao tác này.',
  INVALID_INPUT: 'Thông tin nhập vào chưa hợp lệ.',
  NOT_FOUND: 'Không tìm thấy dữ liệu yêu cầu.',
  CONFLICT: 'Dữ liệu đã thay đổi hoặc bị trùng. Vui lòng tải lại và thử lại.',
  INTERNAL_ERROR: 'Hệ thống đang gặp sự cố. Vui lòng thử lại sau.',
  UNAVAILABLE: 'Dịch vụ hiện chưa sẵn sàng. Vui lòng thử lại sau.',
  METHOD_NOT_ALLOWED: 'Thao tác này không được hỗ trợ.',
  UNSUPPORTED_MEDIA_TYPE: 'Định dạng dữ liệu không được hỗ trợ.',
  SHIFT_UNAVAILABLE: 'Khung giờ này không còn khả dụng.',
  IDEMPOTENCY_CONFLICT: 'Yêu cầu này đã được xử lý trước đó.',
  INVALID_STATE: 'Trạng thái hoặc thời điểm hiện tại không cho phép thao tác này (ví dụ: chỉ được huỷ hoặc đổi lịch trước giờ khám tối thiểu 24 giờ).',
  MIN_LEAD: 'Thời gian đặt lịch chưa đủ sớm.',
  CHANNEL_UNAVAILABLE: 'Kênh thông báo này hiện chưa khả dụng.',
  DEVICE_REQUIRED: 'Cần đăng ký thiết bị trước khi bật thông báo.',
  ALREADY_PAID: 'Lịch hẹn này đã được đặt cọc thành công trước đó.',
  DEPOSIT_EXPIRED: 'Mã QR đặt cọc đã hết hạn. Vui lòng tạo mã mới.',
}

function vietnameseErrorMessage(status: number, code?: string) {
  const normalized = code?.toUpperCase()
  if (normalized && errorMessages[normalized]) return errorMessages[normalized]
  if (normalized?.endsWith('_NOT_FOUND') || status === 404) return 'Không tìm thấy dữ liệu yêu cầu.'
  if (normalized?.includes('CONFLICT') || normalized?.endsWith('_IN_USE') || status === 409) return 'Dữ liệu đã thay đổi hoặc bị trùng. Vui lòng tải lại và thử lại.'
  if (status === 401) return 'Email hoặc mật khẩu không đúng, hoặc phiên đăng nhập đã hết hạn.'
  if (status === 403) return 'Bạn không có quyền thực hiện thao tác này.'
  if (status === 429) return 'Bạn thao tác quá nhiều lần. Vui lòng thử lại sau.'
  if (status === 400) return 'Thông tin gửi lên chưa hợp lệ.'
  if (status === 405) return 'Thao tác này không được hỗ trợ.'
  if (status === 415) return 'Định dạng dữ liệu không được hỗ trợ.'
  if (status >= 500) return 'Hệ thống đang gặp sự cố. Vui lòng thử lại sau.'
  return 'Không thể hoàn tất yêu cầu. Vui lòng thử lại.'
}

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body) headers.set('Content-Type', 'application/json')
  if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`)

  const response = await fetch(`${API_BASE_URL}${path}`, { ...init, headers })
  if (!response.ok) {
    if (response.status === 401 && !path.startsWith('/api/v1/auth/login') && !path.startsWith('/api/v1/auth/register')) {
      unauthorizedHandler?.()
    }
    let code: string | undefined
    try {
      const body = await response.json() as { message?: string; code?: string }
      code = body.code
    } catch {
      // Use the status-based Vietnamese message when the server has no JSON body.
    }
    throw new ApiError(response.status, vietnameseErrorMessage(response.status, code), code)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}
