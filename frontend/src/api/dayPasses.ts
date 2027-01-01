import { apiRequest } from './client'
import type { PaymentMethod } from './fees'

/** Un pago por día: no tiene socio ni datos de la persona. */
export type DayPass = {
  id: number
  paidAt: string
  amount: number
  paymentMethodLabel: string
  /** Quién lo registró. null = es anterior a que se guardara este dato. */
  registeredBy: string | null
}

/** Vale lo mismo con cualquier medio de pago. */
export type DayPassPrice = {
  id: number
  amount: number
  /** Desde qué día rige (AAAA-MM-DD). Puede ser futuro. */
  validFrom: string
}

export function createDayPass(input: { paymentMethod: PaymentMethod; amount: number }) {
  return apiRequest<DayPass>('/api/day-passes', { method: 'POST', body: input })
}

/** Anula un pago por día cargado por error: deja de contar en la caja. */
export function voidDayPass(id: number, reason: string) {
  return apiRequest<DayPass>(`/api/day-passes/${id}/void`, { method: 'POST', body: { reason } })
}

/** El precio que rige hoy. */
export function fetchDayPassPrice(signal?: AbortSignal) {
  return apiRequest<DayPassPrice>('/api/day-passes/price', { signal })
}

/** Todos los precios, del más nuevo al más viejo. */
export function fetchDayPassPriceHistory(signal?: AbortSignal) {
  return apiRequest<DayPassPrice[]>('/api/day-passes/prices', { signal })
}

export function createDayPassPrice(input: Pick<DayPassPrice, 'amount' | 'validFrom'>) {
  return apiRequest<DayPassPrice>('/api/day-passes/prices', { method: 'POST', body: input })
}
