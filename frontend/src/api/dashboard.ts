import { apiRequest } from './client'

/** Socios activos por estado. Con deuda e incompletos se superponen con el estado. */
export type MemberCounts = {
  upToDate: number
  dueSoon: number
  overdue: number
  inactive: number
  withDebt: number
  incomplete: number
}

export type Dashboard = {
  members: MemberCounts
}

export function fetchDashboard(signal?: AbortSignal) {
  return apiRequest<Dashboard>('/api/dashboard', { signal })
}
