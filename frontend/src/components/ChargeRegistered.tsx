import { Link } from 'react-router'
import { formatMoney } from '../lib/format'

type ChargeRegisteredProps = {
  title: string
  amount: number
  detail: string
  anotherLabel: string
  onAnother: () => void
}

/** Confirmación de un cobro que no es de un socio: un día suelto o una bebida. */
export function ChargeRegistered({ title, amount, detail, anotherLabel, onAnother }: ChargeRegisteredProps) {
  return (
    <section className="rounded-2xl bg-white p-6 text-center text-neutral-900">
      <p
        aria-hidden
        className="mx-auto flex size-16 items-center justify-center rounded-full bg-status-active text-3xl font-bold text-brand-black"
      >
        ✓
      </p>
      <h1 className="mt-4 text-2xl font-bold">{title}</h1>
      <p className="mt-2 text-lg">
        <strong>{formatMoney(amount)}</strong> · {detail}
      </p>
      <div className="mt-6 space-y-3">
        <Link
          to="/"
          replace
          className="flex min-h-14 items-center justify-center rounded-xl bg-brand-orange text-lg font-bold text-brand-black"
        >
          Volver al inicio
        </Link>
        <button
          type="button"
          onClick={onAnother}
          className="min-h-12 w-full rounded-xl border-2 border-brand-black font-bold"
        >
          {anotherLabel}
        </button>
      </div>
    </section>
  )
}
