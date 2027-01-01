import { useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { voidDrinkSale } from '../api/drinks'
import type { CashReport } from '../api/reports'
import { formatDate, formatMoney } from '../lib/format'
import { RegisteredBy } from './RegisteredBy'
import { VoidForm } from './VoidForm'

const SHORT_LIST = 5

/** Bebidas vendidas en el mes, en una línea. Al tocarla: cuánto de cada una y las ventas, para poder anularlas. */
export function DrinkSalesList({ drinks: { total, units, byDrink, items } }: Pick<CashReport, 'drinks'>) {
  const queryClient = useQueryClient()
  const [showAll, setShowAll] = useState(false)
  const visible = showAll ? items : items.slice(0, SHORT_LIST)

  return (
    <section aria-label="Bebidas" className="rounded-2xl bg-white text-neutral-900">
      <details>
        <summary className="cursor-pointer p-5 font-bold">
          Bebidas: {units} · {formatMoney(total)}
        </summary>
        <div className="px-5 pb-4">
          <ul aria-label="Por bebida" className="space-y-1">
            {byDrink.map((drink) => (
              <li key={drink.drinkName} className="flex justify-between gap-3">
                <span className="min-w-0 break-words">
                  {drink.units} × {drink.drinkName}
                </span>
                <span className="shrink-0 font-bold">{formatMoney(drink.total)}</span>
              </li>
            ))}
          </ul>
          <h3 className="mt-4 font-bold">Últimas ventas</h3>
          <ul aria-label="Ventas" className="divide-y divide-neutral-200">
            {visible.map(({ id, soldAt, drinkName, quantity, amount, paymentMethodLabel, registeredBy }) => (
              <li key={id} className="py-3">
                <div className="flex justify-between gap-3">
                  <span className="min-w-0 break-words">
                    {formatDate(soldAt).slice(0, 5)} · {quantity} × {drinkName} · {paymentMethodLabel}
                  </span>
                  <span className="shrink-0 font-bold">{formatMoney(amount)}</span>
                </div>
                <RegisteredBy names={[registeredBy]} />
                <VoidForm
                  label={`Anular ${quantity} × ${drinkName} del ${formatDate(soldAt)}`}
                  explanation="Deja de contar como cobrado en la caja."
                  placeholder="Por ejemplo: era otra bebida"
                  onVoid={(reason) => voidDrinkSale(id, reason)}
                  onVoided={() => void queryClient.invalidateQueries({ queryKey: ['members', 'reports', 'cash'] })}
                />
              </li>
            ))}
          </ul>
          {visible.length < items.length && (
            <button
              type="button"
              onClick={() => setShowAll(true)}
              className="mt-2 min-h-12 w-full rounded-xl bg-brand-black font-bold text-white"
            >
              Ver las {items.length} ventas
            </button>
          )}
        </div>
      </details>
    </section>
  )
}
