import { Link, useParams } from 'react-router'
import type { Member } from '../api/members'
import { useIsAdmin } from '../auth/useIsAdmin'
import { BackLink } from '../components/BackLink'
import { DeactivateMember } from '../components/DeactivateMember'
import { ErrorMessage } from '../components/ErrorMessage'
import { FeeHistory } from '../components/FeeHistory'
import { MemberAvatar } from '../components/MemberAvatar'
import { MemberBadges } from '../components/MemberBadges'
import { MemberReminders } from '../components/MemberReminders'
import { dueDateText } from '../lib/dueDateText'
import { formatDate, formatMoney, formatPhone } from '../lib/format'
import { consentText } from '../lib/photoConsent'
import { useMember } from '../lib/useMember'

export function MemberPage() {
  const { id = '' } = useParams()
  const memberQuery = useMember(id)

  return (
    <>
      <BackLink to="/socios" />
      {memberQuery.isPending && <p className="text-neutral-400">Cargando ficha…</p>}
      {memberQuery.isError && (
        <ErrorMessage error={memberQuery.error} onRetry={() => void memberQuery.refetch()} />
      )}
      {memberQuery.isSuccess && <MemberDetail member={memberQuery.data} />}
    </>
  )
}

function MemberDetail({ member }: { member: Member }) {
  const { billing } = member
  const isAdmin = useIsAdmin()

  return (
    <div className="space-y-4">
      <section className="rounded-2xl bg-white p-5 text-neutral-900">
        <div className="flex items-center gap-4">
          <MemberAvatar member={member} className="size-32 text-4xl" />
          <div className="min-w-0 flex-1 space-y-2">
            <h1 className="text-2xl leading-tight font-bold break-words">
              {member.firstName} {member.lastName}
            </h1>
            <MemberBadges billing={billing} incomplete={member.incomplete} />
          </div>
        </div>

        <p className="mt-4 text-lg font-semibold">{dueDateText(billing)}</p>
        {billing.balance > 0 && (
          <p className="text-lg font-semibold text-status-expired">
            Saldo pendiente: {formatMoney(billing.balance)}
          </p>
        )}
        {billing.balance > 0 && (
          <Link
            to={`/socios/${member.id}/saldo`}
            state={{ fromMember: true }}
            className="mt-4 flex min-h-12 items-center justify-center rounded-xl border-2 border-brand-black font-bold"
          >
            Cobrar saldo
          </Link>
        )}
        <Link
          to={`/socios/${member.id}/pago`}
          state={{ fromMember: true }}
          className="mt-4 flex min-h-14 items-center justify-center rounded-xl bg-brand-orange text-lg font-bold text-brand-black"
        >
          Registrar pago
        </Link>
      </section>

      {member.incomplete && (
        <p className="rounded-xl bg-amber-100 p-4 text-amber-900">
          <strong>Registro incompleto:</strong> falta cargar el DNI.
        </p>
      )}

      {member.hasPhoto && !member.photoConsent && (
        <p className="rounded-xl bg-amber-100 p-4 text-amber-900">
          <strong>Falta registrar el consentimiento de la foto.</strong> Pedíselo desde “Foto y permiso”.
        </p>
      )}

      {isAdmin && <MemberReminders memberId={member.id} />}

      <FeeHistory memberId={member.id} />

      <section className="rounded-2xl bg-white p-5 text-neutral-900">
        <h2 className="mb-3 text-lg font-bold">Datos</h2>
        <dl className="space-y-3">
          <DetailRow label="Teléfono" value={formatPhone(member.phone)} />
          <DetailRow label="DNI" value={member.dni} />
          <DetailRow label="Email" value={member.email} />
          <DetailRow label="Nacimiento" value={member.birthDate && formatDate(member.birthDate)} />
          <DetailRow label="Fecha de alta" value={formatDate(member.joinedAt)} />
          {member.registeredBy && <DetailRow label="Lo registró" value={member.registeredBy} />}
          <DetailRow label="Permiso de foto" value={consentText(member)} />
          <DetailRow label="Notas" value={member.notes} />
        </dl>
        <Link
          to={`/socios/${member.id}/editar`}
          className="mt-5 flex min-h-12 items-center justify-center rounded-xl border-2 border-brand-black font-bold"
        >
          Editar datos
        </Link>
        <Link
          to={`/socios/${member.id}/foto`}
          className="mt-3 flex min-h-12 items-center justify-center rounded-xl border-2 border-brand-black font-bold"
        >
          Foto y permiso
        </Link>
      </section>

      {isAdmin && <DeactivateMember member={member} />}
    </div>
  )
}

function DetailRow({ label, value }: { label: string; value: string | null }) {
  return (
    <div className="flex justify-between gap-4">
      <dt className="shrink-0 text-neutral-600">{label}</dt>
      <dd className="min-w-0 text-right font-medium break-words whitespace-pre-line">{value || '—'}</dd>
    </div>
  )
}
