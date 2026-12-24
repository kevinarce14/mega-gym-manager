import { useState } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import type { Fee } from '../api/fees'
import type { Member } from '../api/members'
import { BackLink } from '../components/BackLink'
import { Button } from '../components/Button'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberAvatar } from '../components/MemberAvatar'
import { PaymentForm } from '../components/PaymentForm'
import { dueDateText } from '../lib/dueDateText'
import { formatDate, formatMoney } from '../lib/format'
import { useMember } from '../lib/useMember'

export function RegisterPaymentPage() {
  const { id = '' } = useParams()
  const memberQuery = useMember(id)
  const [registeredFees, setRegisteredFees] = useState<Fee[]>()

  if (registeredFees && memberQuery.data) {
    return <PaymentRegistered member={memberQuery.data} fees={registeredFees} />
  }

  return (
    <>
      <BackLink to={`/socios/${id}`} />
      <h1 className="mb-4 text-2xl font-bold">Registrar pago</h1>
      {memberQuery.isPending && <p className="text-neutral-400">Cargando ficha…</p>}
      {memberQuery.isError && (
        <ErrorMessage error={memberQuery.error} onRetry={() => void memberQuery.refetch()} />
      )}
      {memberQuery.isSuccess && (
        <div className="space-y-4">
          <MemberHeader member={memberQuery.data} />
          <PaymentForm member={memberQuery.data} onRegistered={setRegisteredFees} />
        </div>
      )}
    </>
  )
}

/** Foto y nombre grandes, para confirmar de un vistazo que es la persona correcta. */
function MemberHeader({ member }: { member: Member }) {
  const { billing } = member
  return (
    <section className="rounded-2xl bg-white p-4 text-neutral-900">
      <div className="flex items-center gap-4">
        <MemberAvatar firstName={member.firstName} lastName={member.lastName} className="size-20 text-2xl" />
        <div className="min-w-0 flex-1">
          <p className="text-xl leading-tight font-bold break-words">
            {member.firstName} {member.lastName}
          </p>
          <p className="text-neutral-600">{dueDateText(billing)}</p>
        </div>
      </div>
      {billing.balance > 0 && (
        <p className="mt-3 rounded-xl bg-amber-100 p-3 text-amber-900">
          Debe <strong>{formatMoney(billing.balance)}</strong> de una cuota anterior. Lo que registres acá es
          una cuota nueva y no descuenta esa deuda.
        </p>
      )}
    </section>
  )
}

function PaymentRegistered({ member, fees }: { member: Member; fees: Fee[] }) {
  const navigate = useNavigate()
  const cameFromMember = Boolean((useLocation().state as { fromMember?: boolean } | null)?.fromMember)
  const paid = fees.reduce((sum, fee) => sum + fee.paidAmount, 0)
  const balance = fees.reduce((sum, fee) => sum + fee.balance, 0)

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
      <p className="text-lg">
        Vence el <strong>{formatDate(fees[fees.length - 1].periodEnd)}</strong>
      </p>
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
