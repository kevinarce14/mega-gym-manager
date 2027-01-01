import { apiRequest } from './client'

export type Employee = {
  id: number
  name: string
  /** Su cuenta de Google. */
  email: string
  /** true = usó la invitación y falta aprobarlo: todavía no puede entrar. */
  pending: boolean
}

/** Lo que ve el empleado al abrir el QR. */
export type Invitation = {
  employeeName: string
  expiresAt: string
}

/** Primero los pendientes. No incluye a los que ya no tienen acceso. */
export function fetchEmployees(signal?: AbortSignal) {
  return apiRequest<Employee[]>('/api/employees', { signal })
}

/** Código para el QR: sirve una sola vez y vence a los 15 minutos. */
export function inviteEmployee(name: string) {
  return apiRequest<{ token: string; expiresAt: string }>('/api/employees/invitations', {
    method: 'POST',
    body: { name },
  })
}

export function approveEmployee(id: number) {
  return apiRequest<Employee>(`/api/employees/${id}/approve`, { method: 'POST' })
}

/** Rechaza a un pendiente, o le quita el acceso a un empleado. Lo que registró se conserva. */
export function revokeEmployee(id: number) {
  return apiRequest<void>(`/api/employees/${id}`, { method: 'DELETE' })
}

const invitationPath = (token: string) => `/api/public/invitations/${encodeURIComponent(token)}`

export function fetchInvitation(token: string, signal?: AbortSignal) {
  return apiRequest<Invitation>(invitationPath(token), { signal, anonymous: true })
}

/** credential: el ID token que entrega Google. No inicia sesión: falta la aprobación del dueño. */
export function acceptInvitation(token: string, credential: string) {
  return apiRequest<Employee>(invitationPath(token), { method: 'POST', body: { credential }, anonymous: true })
}
