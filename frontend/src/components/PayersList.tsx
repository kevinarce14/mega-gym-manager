import { useState } from 'react'
import { Link } from 'react-router'
import type { Payer } from '../api/reports'
import { formatDate, formatMoney } from '../lib/format'
import { formatMonth } from '../lib/month'
import { RegisteredBy } from './RegisteredBy'

const SHORT_LIST = 10

/** Quiénes pagaron en el mes, numerados y en orden de pago, como en un libro de caja. */
export function PayersList({ month, payers }: { month: string; payers: Payer[] }) {
  const [showAll, setShowAll] = useState(false)
  const newMembers = payers.filter((payer) => payer.joinedThisMonth).length
  const visible = showAll ? payers : payers.slice(0, SHORT_LIST)

  return (
    <section aria-label="Quiénes pagaron" className="rounded-2xl bg-white p-5 text-neutral-900">
      <h2 className="text-lg font-bold">Pagaron en {formatMonth(month)}</h2>
      <p className="text-neutral-600">
        {payers.length === 1 ? '1 socio' : `${payers.length} socios`}
        {newMembers > 0 && ` (${newMembers === 1 ? '1 nuevo' : `${newMembers} nuevos`})`}
      </p>
      <ol className="mt-2 divide-y divide-neutral-200">
        {visible.map((payer, index) => (
          <li key={payer.memberId}>
            {payer.active ? (
              <Link to={`/socios/${payer.memberId}`} className="block active:bg-neutral-200">
                <PayerRow number={index + 1} payer={payer} />
              </Link>
            ) : (
              <PayerRow number={index + 1} payer={payer} />
            )}
          </li>
        ))}
      </ol>
      {visible.length < payers.length && (
        <button
          type="button"
          onClick={() => setShowAll(true)}
          className="mt-3 min-h-12 w-full rounded-xl bg-brand-black font-bold text-white"
        >
          Ver los {payers.length}
        </button>
      )}
    </section>
  )
}

function PayerRow({ number, payer }: { number: number; payer: Payer }) {
  return (
    <span className="flex gap-3 py-3">
      <span className="min-w-7 shrink-0 text-right text-neutral-600 tabular-nums">{number}.</span>
      <span className="min-w-0 flex-1">
        <span className="flex flex-wrap items-center gap-x-2 gap-y-1">
          <span className="min-w-0 font-bold break-words">
            {payer.firstName} {payer.lastName}
          </span>
          {payer.joinedThisMonth && (
            <span className="rounded-full bg-brand-orange px-2 text-sm font-semibold text-brand-black">Nuevo</span>
          )}
          {payer.hasDebt && (
            <span className="rounded-full border border-status-expired px-2 text-sm font-semibold text-status-expired">
              Con deuda
            </span>
          )}
        </span>
        <span className="block text-sm text-neutral-600">
          {formatDate(payer.paidAt).slice(0, 5)} · {payer.paymentMethodLabels.join(' y ')}
        </span>
        <RegisteredBy names={payer.registeredBy} />
      </span>
      <span className="shrink-0 font-bold">{formatMoney(payer.total)}</span>
    </span>
  )
}
