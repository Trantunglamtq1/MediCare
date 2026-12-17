import { clearSession, request, saveSession, type ClientIdentity, type ClientSession } from './http'

type LoginResponse = {
  token: string
  tokenType: string
  expiresAt: string
  identity: ClientIdentity
}

export async function login(email: string, password: string): Promise<ClientSession> {
  const response = await request<LoginResponse>('/api/v1/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  })
  const session: ClientSession = { ...response.identity, token: response.token, expiresAt: response.expiresAt }
  saveSession(session)
  return session
}

export async function registerPatient(email: string, fullName: string, password: string) {
  await request<ClientIdentity>('/api/v1/auth/register', {
    method: 'POST',
    body: JSON.stringify({ email, fullName, password }),
  })
  return login(email, password)
}

export async function logout() {
  try {
    await request<void>('/api/v1/auth/logout', { method: 'POST' })
  } finally {
    clearSession()
  }
}
