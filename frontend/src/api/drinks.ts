import { apiRequest } from './client'
import type { PaymentMethod } from './fees'

/** Una bebida de la lista. Vale lo mismo con cualquier medio de pago. */
export type Drink = {
  id: number
  name: string
  price: number
}

export type DrinkInput = Pick<Drink, 'name' | 'price'>

export type DrinkSale = {
  id: number
  soldAt: string
  /** Copia del nombre al momento de la venta, u "Otra". */
  drinkName: string
  quantity: number
  /** Total cobrado, por todas las unidades. */
  amount: number
  paymentMethodLabel: string
  /** Quién lo registró. null = es anterior a que se guardara este dato. */
  registeredBy: string | null
}

/** Una bebida de la lista, o "Otra" con el monto escrito a mano. */
export type DrinkSaleInput = { paymentMethod: PaymentMethod } & (
  | { drinkId: number; quantity: number }
  | { amount: number }
)

export function fetchDrinks(signal?: AbortSignal) {
  return apiRequest<Drink[]>('/api/drinks', { signal })
}

export function createDrink(input: DrinkInput) {
  return apiRequest<Drink>('/api/drinks', { method: 'POST', body: input })
}

export function updateDrink(id: number, input: DrinkInput) {
  return apiRequest<Drink>(`/api/drinks/${id}`, { method: 'PUT', body: input })
}

/** La quita de la lista. Lo ya vendido sigue en la caja. */
export function deleteDrink(id: number) {
  return apiRequest<void>(`/api/drinks/${id}`, { method: 'DELETE' })
}

export function createDrinkSale(input: DrinkSaleInput) {
  return apiRequest<DrinkSale>('/api/drink-sales', { method: 'POST', body: input })
}

/** Anula una venta cargada por error: deja de contar en la caja. */
export function voidDrinkSale(id: number, reason: string) {
  return apiRequest<DrinkSale>(`/api/drink-sales/${id}/void`, { method: 'POST', body: { reason } })
}
