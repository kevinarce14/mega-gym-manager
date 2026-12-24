import { apiRequest } from './client'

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
  photoConsent: boolean
  joinedAt: string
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
