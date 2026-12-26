import { apiRequest } from './client'
import type { PaymentMethod } from './fees'

export type Price = {
  id: number
  paymentMethod: PaymentMethod
  paymentMethodLabel: string
  amount: number
  /** Desde qué día rige (AAAA-MM-DD). Puede ser futuro. */
  validFrom: string
}

/** Todos los precios, del más nuevo al más viejo. */
export function fetchPriceHistory(signal?: AbortSignal) {
  return apiRequest<Price[]>('/api/prices/history', { signal })
}

export function createPrice(input: Pick<Price, 'paymentMethod' | 'amount' | 'validFrom'>) {
  return apiRequest<Price>('/api/prices', { method: 'POST', body: input })
}
