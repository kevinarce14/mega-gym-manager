import type { Session } from '../auth/session'
import { apiRequest } from './client'

export type Credentials = {
  username: string
  password: string
}

export function login(credentials: Credentials) {
  return apiRequest<Session>('/api/auth/login', { method: 'POST', body: credentials })
}

/** credential: el ID token que entrega Google. Devuelve la misma sesión que el login con contraseña. */
export function loginWithGoogle(credential: string) {
  return apiRequest<Session>('/api/auth/google', { method: 'POST', body: { credential } })
}

/** Cambia la contraseña del usuario de la sesión, que sigue abierta. */
export function changePassword(input: { currentPassword: string; newPassword: string }) {
  return apiRequest<void>('/api/auth/password', { method: 'PUT', body: input })
}
