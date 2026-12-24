import { Link, useLocation, useNavigate } from 'react-router'
import type { Member } from '../api/members'
import { formatDate, formatMoney } from '../lib/format'
import { Button } from './Button'

type PaymentRegisteredProps = {
  member: Member
  paid: number
  /** Nuevo vencimiento. No va al cobrar un saldo, porque no cambia. */
  dueDate?: string
  balance: number
}

/** Confirmación de un pago. */
export function PaymentRegistered({ member, paid, dueDate, balance }: PaymentRegisteredProps) {
  const navigate = useNavigate()
  const cameFromMember = Boolean((useLocation().state as { fromMember?: boolean } | null)?.fromMember)

  /** Si se vino de la ficha, vuelve a ella; si no, la abre en lugar de esta pantalla. */
  function openMember() {
    if (cameFromMember) void navigate(-1)
    else void navigate(`/socios/${member.id}`, { replace: true })
  }

  return (
    <section className="rounded-2xl bg-white p-6 text-center text-neutral-900">
      <p
        aria-hidden
        className="mx-auto flex size-16 items-center justify-center rounded-full bg-status-active text-3xl font-bold text-brand-black"
      >
        ✓
      </p>
      <h1 className="mt-4 text-2xl font-bold">Pago registrado</h1>
      <p className="mt-2 text-lg">
        {member.firstName} {member.lastName} pagó <strong>{formatMoney(paid)}</strong>
      </p>
      {dueDate && (
        <p className="text-lg">
          Vence el <strong>{formatDate(dueDate)}</strong>
        </p>
      )}
      {balance > 0 && (
        <p className="mt-1 text-lg font-bold text-status-expired">Queda debiendo {formatMoney(balance)}</p>
      )}
      <div className="mt-6 space-y-3">
        <Button onClick={openMember}>Ver ficha</Button>
        <Link
          to="/pagos/nuevo"
          replace
          className="flex min-h-12 items-center justify-center rounded-xl border-2 border-brand-black font-bold"
        >
          Registrar otro pago
        </Link>
      </div>
    </section>
  )
}
