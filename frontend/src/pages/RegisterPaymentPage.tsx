import { useState } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import type { Fee } from '../api/fees'
import { BackLink } from '../components/BackLink'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberHeader } from '../components/MemberHeader'
import { PaymentForm } from '../components/PaymentForm'
import { PaymentRegistered } from '../components/PaymentRegistered'
import { formatMoney } from '../lib/format'
import { useMember } from '../lib/useMember'

export function RegisterPaymentPage() {
  const { id = '' } = useParams()
  const location = useLocation()
  const memberQuery = useMember(id)
  const [fees, setFees] = useState<Fee[]>()
  const member = memberQuery.data

  if (fees && member) {
    return (
      <PaymentRegistered
        member={member}
        paid={fees.reduce((sum, fee) => sum + fee.paidAmount, 0)}
        dueDate={fees[fees.length - 1].periodEnd}
        balance={fees.reduce((sum, fee) => sum + fee.balance, 0)}
      />
    )
  }

  return (
    <>
      <BackLink to={`/socios/${id}`} />
      <h1 className="mb-4 text-2xl font-bold">Registrar pago</h1>
      {memberQuery.isPending && <p className="text-neutral-400">Cargando ficha…</p>}
      {memberQuery.isError && (
        <ErrorMessage error={memberQuery.error} onRetry={() => void memberQuery.refetch()} />
      )}
      {member && (
        <div className="space-y-4">
          <MemberHeader member={member}>
            {member.billing.balance > 0 && (
              <div className="mt-3 rounded-xl bg-amber-100 p-3 text-amber-900">
                <p>
                  Debe <strong>{formatMoney(member.billing.balance)}</strong> de una cuota anterior. Lo que
                  registres acá es una cuota nueva y no descuenta esa deuda.
                </p>
                <Link
                  to={`/socios/${id}/saldo`}
                  replace
                  state={location.state}
                  className="inline-flex min-h-11 items-center font-bold underline"
                >
                  Cobrar el saldo
                </Link>
              </div>
            )}
          </MemberHeader>
          <PaymentForm member={member} onRegistered={setFees} />
        </div>
      )}
    </>
  )
}
