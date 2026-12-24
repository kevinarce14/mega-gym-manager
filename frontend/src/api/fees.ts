import { apiRequest } from './client'

export type PaymentMethod = 'CASH' | 'TRANSFER' | 'MERCADO_PAGO'

export const PAYMENT_METHODS: { value: PaymentMethod; label: string }[] = [
  { value: 'CASH', label: 'Efectivo' },
  { value: 'TRANSFER', label: 'Transferencia' },
  { value: 'MERCADO_PAGO', label: 'Mercado Pago' },
]

export type Payment = {
  id: number
  paidAt: string
  amount: number
  paymentMethodLabel: string
  voided: boolean
  voidReason: string | null
}

/** Una cuota (un mes) con sus pagos. */
export type Fee = {
  id: number
  periodStart: string
  periodEnd: string
  amountDue: number
  paidAmount: number
  balance: number
  paymentMethodLabel: string
  status: 'PAID' | 'PARTIAL' | 'VOIDED'
  payments: Payment[]
}

export type FeePreview = {
  periodStart: string
  periodEnd: string
  total: number
}

export type FeeTerms = {
  paymentMethod: PaymentMethod
  months: number
  paidAt: string
}

/** Calcula el vencimiento y el total sin registrar nada. */
export function fetchFeePreview(memberId: number, terms: FeeTerms, signal?: AbortSignal) {
  const params = new URLSearchParams({ ...terms, months: String(terms.months) })
  return apiRequest<FeePreview>(`/api/members/${memberId}/fees/preview?${params}`, { signal })
}

/** Registra una cuota por mes, con lo que entregó el socio. Si es menos que el total, queda saldo. */
export function createFees(memberId: number, input: FeeTerms & { amount: number }) {
  return apiRequest<Fee[]>(`/api/members/${memberId}/fees`, { method: 'POST', body: input })
}
