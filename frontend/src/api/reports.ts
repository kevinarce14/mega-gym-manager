import type { PaymentMethod } from './fees'
import { apiRequest } from './client'
import type { DayPass } from './dayPasses'
import type { DrinkSale } from './drinks'
import type { MemberSummary } from './members'

/** Los meses van como "AAAA-MM". */
export type CashReport = {
  month: string
  total: number
  payments: number
  byMethod: {
    paymentMethod: PaymentMethod
    paymentMethodLabel: string
    total: number
    payments: number
  }[]
  /** Quiénes pagaron en el mes: uno por socio, en el orden en que pagaron. */
  payers: Payer[]
  /** Pagos por día. Ya están sumados en el total y en cada medio. */
  dayPasses: { total: number; items: DayPass[] }
  /** Bebidas vendidas. También están sumadas en el total y en cada medio. */
  drinks: {
    total: number
    units: number
    byDrink: { drinkName: string; units: number; total: number }[]
    /** Cada venta, primero las más nuevas. */
    items: DrinkSale[]
  }
}

export type Payer = {
  memberId: number
  firstName: string
  lastName: string
  /** false = hoy está dado de baja, y no tiene ficha para abrir. */
  active: boolean
  paidAt: string
  paymentMethodLabels: string[]
  /** Quiénes le cobraron. Vacía si es anterior a que se guardara este dato. */
  registeredBy: string[]
  total: number
  joinedThisMonth: boolean
  hasDebt: boolean
}

export type DebtorsReport = {
  totalBalance: number
  /** daysOverdue: 0 si la cuota está vigente (solo debe un saldo); null si nunca pagó. */
  debtors: { member: MemberSummary; daysOverdue: number | null }[]
}

export type Movement = {
  memberId: number
  firstName: string
  lastName: string
  date: string
  /** false = hoy está dado de baja, y no tiene ficha para abrir. */
  active: boolean
  /** Hasta hoy no tiene ningún pago válido. */
  neverPaid: boolean
}

export type MembersMovementReport = {
  month: string
  joined: Movement[]
  returned: Movement[]
  left: Movement[]
}

export function fetchCashReport(month: string, signal?: AbortSignal) {
  return apiRequest<CashReport>(`/api/reports/cash?month=${month}`, { signal })
}

export function fetchDebtorsReport(signal?: AbortSignal) {
  return apiRequest<DebtorsReport>('/api/reports/debtors', { signal })
}

export function fetchMembersMovement(month: string, signal?: AbortSignal) {
  return apiRequest<MembersMovementReport>(`/api/reports/members-movement?month=${month}`, { signal })
}
