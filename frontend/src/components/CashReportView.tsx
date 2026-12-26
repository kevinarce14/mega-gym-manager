import type { CashReport } from '../api/reports'
import { formatMoney } from '../lib/format'

const countText = (payments: number) => (payments === 1 ? '1 pago' : `${payments} pagos`)

/** Caja del mes: el total y cuánto entró por cada medio de pago. */
export function CashReportView({ report }: { report: CashReport }) {
  return (
    <section aria-label="Caja del mes" className="rounded-2xl bg-white p-5 text-neutral-900">
      <p className="font-medium text-neutral-600">Total cobrado</p>
      <p className="text-4xl font-bold break-words">{formatMoney(report.total)}</p>
      <p className="mt-1 text-neutral-600">
        {report.payments === 0 ? 'No hay pagos registrados este mes.' : countText(report.payments)}
      </p>

      <ul className="mt-6 space-y-5">
        {report.byMethod.map(({ paymentMethod, paymentMethodLabel, total, payments }) => (
          <li key={paymentMethod}>
            <div className="flex items-baseline justify-between gap-3">
              <span className="font-medium">{paymentMethodLabel}</span>
              <span className="text-lg font-bold">{formatMoney(total)}</span>
            </div>
            {/* La barra repite lo que ya dice el monto: solo ayuda a comparar de un vistazo. */}
            <div aria-hidden className="mt-1 h-2 rounded-sm bg-neutral-200">
              <div
                className="h-2 rounded-sm bg-brand-orange"
                style={{ width: `${report.total > 0 ? (total / report.total) * 100 : 0}%` }}
              />
            </div>
            <p className="mt-1 text-sm text-neutral-600">{countText(payments)}</p>
          </li>
        ))}
      </ul>
    </section>
  )
}
