import { apiRequest } from './client'

export type PaymentMethod = 'CASH' | 'TRANSFER' | 'MERCADO_PAGO'

/** Del más usado al menos usado, en el mismo orden que el backend. */
export const PAYMENT_METHODS: { value: PaymentMethod; label: string }[] = [
  { value: 'CASH', label: 'Efectivo' },
  { value: 'MERCADO_PAGO', label: 'Mercado Pago' },
  { value: 'TRANSFER', label: 'Transferencia' },
]

export type Payment = {
  id: number
  paidAt: string
  amount: number
  paymentMethodLabel: string
  voided: boolean
  voidReason: string | null
  /** Quién lo registró. null = es anterior a que se guardara este dato. */
  registeredBy: string | null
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

/** Historial de cuotas, de la más nueva a la más vieja, incluidas las anuladas. */
export function fetchFees(memberId: number, signal?: AbortSignal) {
  return apiRequest<Fee[]>(`/api/members/${memberId}/fees`, { signal })
}

export type BalancePayment = {
  paymentMethod: PaymentMethod
  amount: number
  paidAt: string
}

/** Paga el saldo de una cuota, completo o una parte. Devuelve la cuota actualizada. */
export function payBalance(feeId: number, input: BalancePayment) {
  return apiRequest<Fee>(`/api/fees/${feeId}/payments`, { method: 'POST', body: input })
}

/** Anula un pago cargado por error: queda en el historial con su motivo. */
export function voidPayment(paymentId: number, reason: string) {
  return apiRequest<Fee>(`/api/payments/${paymentId}/void`, { method: 'POST', body: { reason } })
}
