import { useQueryClient } from '@tanstack/react-query'
import { voidDayPass } from '../api/dayPasses'
import type { CashReport } from '../api/reports'
import { formatDate, formatMoney } from '../lib/format'
import { RegisteredBy } from './RegisteredBy'
import { VoidForm } from './VoidForm'

/** Pagos por día del mes: cuántos fueron y cuánto sumaron. Al tocarlo se ve cada uno, para poder anularlo. */
export function DayPassesList({ dayPasses: { total, items } }: Pick<CashReport, 'dayPasses'>) {
  const queryClient = useQueryClient()

  return (
    <section aria-label="Días sueltos" className="rounded-2xl bg-white text-neutral-900">
      <details>
        <summary className="cursor-pointer p-5 font-bold">
          Días sueltos: {items.length} · {formatMoney(total)}
        </summary>
        <ul className="divide-y divide-neutral-200 px-5 pb-3">
          {items.map(({ id, paidAt, paymentMethodLabel, amount, registeredBy }) => (
            <li key={id} className="py-3">
              <div className="flex justify-between gap-3">
                <span>
                  {formatDate(paidAt).slice(0, 5)} · {paymentMethodLabel}
                </span>
                <span className="font-bold">{formatMoney(amount)}</span>
              </div>
              <RegisteredBy names={[registeredBy]} />
              <VoidForm
                label={`Anular el día de ${formatMoney(amount)} del ${formatDate(paidAt)}`}
                explanation="Deja de contar como cobrado en la caja."
                placeholder="Por ejemplo: lo cargué dos veces"
                onVoid={(reason) => voidDayPass(id, reason)}
                onVoided={() => void queryClient.invalidateQueries({ queryKey: ['members', 'reports', 'cash'] })}
              />
            </li>
          ))}
        </ul>
      </details>
    </section>
  )
}
