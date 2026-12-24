import type { Session } from '../auth/session'
import { apiRequest } from './client'

export type Credentials = {
  username: string
  password: string
}

export function login(credentials: Credentials) {
  return apiRequest<Session>('/api/auth/login', { method: 'POST', body: credentials })
}
