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
  window.dispatchEvent(new Event('medicare-auth-changed'))
}

export function onUnauthorized(handler: (() => void) | null) {
  unauthorizedHandler = handler
}

export async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body) headers.set('Content-Type', 'application/json')
  if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`)

  const response = await fetch(`${API_BASE_URL}${path}`, { ...init, headers })
  if (!response.ok) {
    if (response.status === 401) unauthorizedHandler?.()
    let message = `Request failed with ${response.status}`
    let code: string | undefined
    try {
      const body = await response.json() as { message?: string; code?: string }
      message = body.message ?? body.code ?? message
      code = body.code
    } catch {
      // Keep the stable status-based message when the server has no JSON body.
    }
    throw new ApiError(response.status, message, code)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}
