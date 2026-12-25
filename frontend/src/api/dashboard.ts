import { apiRequest } from './client'
import type { Reminder } from './reminders'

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
  reminders: Reminder[]
}

export function fetchDashboard(signal?: AbortSignal) {
  return apiRequest<Dashboard>('/api/dashboard', { signal })
}
