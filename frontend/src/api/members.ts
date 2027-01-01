import { apiRequest, apiRequestBlob } from './client'
import type { PhotoConsent } from './consents'

export type MemberStatus = 'UP_TO_DATE' | 'DUE_SOON' | 'OVERDUE' | 'INACTIVE'

export type MemberBilling = {
  status: MemberStatus
  statusLabel: string
  /** Vencimiento de la última cuota (AAAA-MM-DD). null si nunca pagó. */
  dueDate: string | null
  /** Suma de los saldos pendientes. Mayor a cero = con deuda. */
  balance: number
}

/** Un socio en la lista. */
export type MemberSummary = {
  id: number
  firstName: string
  lastName: string
  phone: string
  dni: string | null
  hasPhoto: boolean
  incomplete: boolean
  billing: MemberBilling
}

/** Ficha completa. */
export type Member = MemberSummary & {
  birthDate: string | null
  email: string | null
  notes: string | null
  /** Su última decisión sobre la foto. null = todavía no se le preguntó. */
  photoConsent: PhotoConsent | null
  joinedAt: string
  /** Quién lo registró. null = es anterior a que se guardara este dato. */
  registeredBy: string | null
}

export type MemberFilters = {
  search?: string
  status?: MemberStatus
  withDebt?: boolean
  incomplete?: boolean
}

export function fetchMembers(filters: MemberFilters, signal?: AbortSignal) {
  const params = new URLSearchParams()
  if (filters.search) params.set('search', filters.search)
  if (filters.status) params.set('status', filters.status)
  if (filters.withDebt) params.set('withDebt', 'true')
  if (filters.incomplete) params.set('incomplete', 'true')
  return apiRequest<MemberSummary[]>(`/api/members?${params}`, { signal })
}

export function fetchMember(id: string, signal?: AbortSignal) {
  return apiRequest<Member>(`/api/members/${encodeURIComponent(id)}`, { signal })
}

/** La foto como archivo en memoria. Un <img src="/api/..."> no sirve: el navegador no mandaría el token. */
export function fetchMemberPhoto(id: number, signal?: AbortSignal) {
  return apiRequestBlob(`/api/members/${id}/photo`, { signal })
}

/** Carga o reemplaza la foto. El socio tiene que tener guardado su consentimiento. */
export function uploadMemberPhoto(id: number, photo: Blob) {
  const body = new FormData()
  body.append('file', photo, 'foto.jpg')
  return apiRequest<void>(`/api/members/${id}/photo`, { method: 'PUT', body })
}

export function deleteMemberPhoto(id: number) {
  return apiRequest<void>(`/api/members/${id}/photo`, { method: 'DELETE' })
}

/** Datos editables. Al editar se reemplazan todos: un opcional en null queda vacío. */
export type MemberInput = {
  firstName: string
  lastName: string
  phone: string
  dni: string | null
  birthDate: string | null
  email: string | null
  notes: string | null
  /** null = hoy al crear; al editar, se conserva la que tenía. */
  joinedAt: string | null
}

export function createMember(input: MemberInput) {
  return apiRequest<Member>('/api/members', { method: 'POST', body: input })
}

export function updateMember(id: number, input: MemberInput) {
  return apiRequest<Member>(`/api/members/${id}`, { method: 'PUT', body: input })
}

/** Baja lógica: el socio deja de aparecer, pero sus pagos se conservan. */
export function deactivateMember(id: number) {
  return apiRequest<void>(`/api/members/${id}`, { method: 'DELETE' })
}

/** Reactiva a un socio dado de baja, con sus datos y pagos anteriores. */
export function reactivateMember(id: number) {
  return apiRequest<Member>(`/api/members/${id}/reactivate`, { method: 'POST' })
}
