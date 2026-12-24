import { useState } from 'react'
import { useParams } from 'react-router'
import type { Member } from '../api/members'
import { BackLink } from '../components/BackLink'
import { BalanceForm } from '../components/BalanceForm'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberHeader } from '../components/MemberHeader'
import { PaymentRegistered } from '../components/PaymentRegistered'
import { useFees } from '../lib/useFees'
import { useMember } from '../lib/useMember'

/** Cobra el saldo pendiente. Si hay varias cuotas con deuda, empieza por la más vieja. */
export function PayBalancePage() {
  const { id = '' } = useParams()
  const memberQuery = useMember(id)
  const [result, setResult] = useState<{ paid: number; balance: number }>()

  if (result && memberQuery.data) {
    return <PaymentRegistered member={memberQuery.data} {...result} />
  }

  return (
    <>
      <BackLink to={`/socios/${id}`} />
      <h1 className="mb-4 text-2xl font-bold">Cobrar saldo</h1>
      {memberQuery.isPending && <p className="text-neutral-400">Cargando ficha…</p>}
      {memberQuery.isError && (
        <ErrorMessage error={memberQuery.error} onRetry={() => void memberQuery.refetch()} />
      )}
      {memberQuery.isSuccess && (
        <div className="space-y-4">
          <MemberHeader member={memberQuery.data} />
          <OldestBalance member={memberQuery.data} onPaid={setResult} />
        </div>
      )}
    </>
  )
}

type OldestBalanceProps = {
  member: Member
  onPaid: (result: { paid: number; balance: number }) => void
}

function OldestBalance({ member, onPaid }: OldestBalanceProps) {
  const feesQuery = useFees(member.id)

  if (feesQuery.isPending) return <p className="text-neutral-400">Cargando cuotas…</p>
  if (feesQuery.isError) {
    return <ErrorMessage error={feesQuery.error} onRetry={() => void feesQuery.refetch()} />
  }

  // El historial viene de la más nueva a la más vieja.
  const withBalance = feesQuery.data.filter((fee) => fee.status === 'PARTIAL')
  const oldest = withBalance.at(-1)
  if (!oldest) return <p className="text-neutral-400">No tiene saldo pendiente.</p>

  const totalBalance = withBalance.reduce((sum, fee) => sum + fee.balance, 0)
  return (
    <>
      {withBalance.length > 1 && (
        <p className="rounded-xl bg-amber-100 p-3 text-amber-900">
          Debe {withBalance.length} cuotas. Se cobra primero la más vieja.
        </p>
      )}
      {/* key: si cambia la cuota o su saldo, el formulario arranca de nuevo con el monto correcto. */}
      <BalanceForm
        key={`${oldest.id}-${oldest.balance}`}
        fee={oldest}
        onPaid={(paid) => onPaid({ paid, balance: totalBalance - paid })}
      />
    </>
  )
}
