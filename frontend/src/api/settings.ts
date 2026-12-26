import { apiRequest } from './client'

export type Settings = {
  gymName: string
  dueSoonDays: number
  inactiveAfterMonths: number
  reminderBeforeDays: number
  reminderOverdueAfterDays: number
  reminderOverdueUntilDays: number
  beforeMessage: string
  dueMessage: string
  overdueMessage: string
  balanceMessage: string
}

export function fetchSettings(signal?: AbortSignal) {
  return apiRequest<Settings>('/api/settings', { signal })
}

/** Reemplaza toda la configuración. */
export function updateSettings(settings: Settings) {
  return apiRequest<Settings>('/api/settings', { method: 'PUT', body: settings })
}
