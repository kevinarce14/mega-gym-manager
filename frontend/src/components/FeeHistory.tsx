import { useState } from 'react'
import type { Fee, Payment } from '../api/fees'
import { useIsAdmin } from '../auth/useIsAdmin'
import { formatDate, formatMoney } from '../lib/format'
import { useFees } from '../lib/useFees'
import { ErrorMessage } from './ErrorMessage'
import { RegisteredBy } from './RegisteredBy'
import { VoidPayment } from './VoidPayment'

/** Cuántas cuotas se ven sin tocar "Ver todas". */
const RECENT_FEES = 3

const FEE_STATUS: Record<Fee['status'], { label: string; className: string }> = {
  PAID: { label: 'Pagada', className: 'bg-status-active text-brand-black' },
  PARTIAL: { label: 'Con saldo', className: 'bg-status-expired text-white' },
  VOIDED: { label: 'Anulada', className: 'bg-status-inactive text-white' },
}

export function FeeHistory({ memberId }: { memberId: number }) {
  const feesQuery = useFees(memberId)
  const [showAll, setShowAll] = useState(false)
  const fees = feesQuery.data ?? []
  const visibleFees = showAll ? fees : fees.slice(0, RECENT_FEES)

  return (
    <section aria-label="Cuotas y pagos" className="rounded-2xl bg-white p-5 text-neutral-900">
      <h2 className="mb-3 text-lg font-bold">Cuotas y pagos</h2>
      {feesQuery.isPending && <p className="text-neutral-600">Cargando cuotas…</p>}
      {feesQuery.isError && (
        <ErrorMessage error={feesQuery.error} onRetry={() => void feesQuery.refetch()} />
      )}
      {feesQuery.isSuccess && fees.length === 0 && (
        <p className="text-neutral-600">Todavía no tiene pagos.</p>
      )}

      <ul className="divide-y divide-neutral-200">
        {visibleFees.map((fee) => (
          <FeeItem key={fee.id} fee={fee} />
        ))}
      </ul>

      {fees.length > visibleFees.length && (
        <button
          type="button"
          onClick={() => setShowAll(true)}
          className="mt-2 min-h-11 w-full font-bold underline"
        >
          Ver todas ({fees.length})
        </button>
      )}
    </section>
  )
}

function FeeItem({ fee }: { fee: Fee }) {
  const status = FEE_STATUS[fee.status]
  return (
    <li className="py-4 first:pt-0">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="font-bold">
            {formatDate(fee.periodStart)} al {formatDate(fee.periodEnd)}
          </p>
          <p className="text-sm text-neutral-600">Cuota de {formatMoney(fee.amountDue)}</p>
        </div>
        <span className={`shrink-0 rounded-full px-3 py-0.5 text-sm font-semibold ${status.className}`}>
          {status.label}
        </span>
      </div>
      {fee.status === 'PARTIAL' && (
        <p className="mt-1 font-semibold text-status-expired">Falta pagar {formatMoney(fee.balance)}</p>
      )}
      <ul className="mt-2 space-y-2">
        {fee.payments.map((payment) => (
          <PaymentItem key={payment.id} payment={payment} />
        ))}
      </ul>
    </li>
  )
}

function PaymentItem({ payment }: { payment: Payment }) {
  const isAdmin = useIsAdmin()
  const description = `${formatDate(payment.paidAt)} · ${payment.paymentMethodLabel}`
  if (payment.voided) {
    return (
      <li className="rounded-xl bg-neutral-100 px-3 py-2 text-neutral-600">
        <p className="flex justify-between gap-3">
          <span>{description}</span>
          <s>{formatMoney(payment.amount)}</s>
        </p>
        <RegisteredBy names={[payment.registeredBy]} />
        <p className="text-sm break-words">Pago anulado: {payment.voidReason}</p>
      </li>
    )
  }

  return (
    <li className="rounded-xl bg-neutral-100 px-3 py-2">
      <p className="flex justify-between gap-3">
        <span>{description}</span>
        <strong>{formatMoney(payment.amount)}</strong>
      </p>
      <RegisteredBy names={[payment.registeredBy]} />
      {isAdmin && <VoidPayment payment={payment} />}
    </li>
  )
}
