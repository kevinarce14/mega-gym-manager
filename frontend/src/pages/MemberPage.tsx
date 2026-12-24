import { useQuery } from '@tanstack/react-query'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { fetchMember, type Member } from '../api/members'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberAvatar } from '../components/MemberAvatar'
import { MemberBadges } from '../components/MemberBadges'
import { dueDateText } from '../lib/dueDateText'
import { formatDate, formatMoney, formatPhone } from '../lib/format'

export function MemberPage() {
  const { id = '' } = useParams()
  const memberQuery = useQuery({
    queryKey: ['members', 'detail', id],
    queryFn: ({ signal }) => fetchMember(id, signal),
  })

  return (
    <>
      <BackLink />
      {memberQuery.isPending && <p className="text-neutral-400">Cargando ficha…</p>}
      {memberQuery.isError && (
        <ErrorMessage error={memberQuery.error} onRetry={() => void memberQuery.refetch()} />
      )}
      {memberQuery.isSuccess && <MemberDetail member={memberQuery.data} />}
    </>
  )
}

/** Vuelve a la lista tal como estaba (con su búsqueda). Si se entró directo por la URL, va a la lista completa. */
function BackLink() {
  const navigate = useNavigate()
  const cameFromApp = useLocation().key !== 'default'

  return (
    <Link
      to="/socios"
      onClick={(event) => {
        if (!cameFromApp) return
        event.preventDefault()
        void navigate(-1)
      }}
      className="mb-2 inline-flex min-h-11 items-center font-medium text-brand-orange"
    >
      ← Volver
    </Link>
  )
}

function MemberDetail({ member }: { member: Member }) {
  const { billing } = member

  return (
    <div className="space-y-4">
      <section className="rounded-2xl bg-white p-5 text-neutral-900">
        <div className="flex items-center gap-4">
          <MemberAvatar
            firstName={member.firstName}
            lastName={member.lastName}
            className="size-24 text-3xl"
          />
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
      </section>

      {member.incomplete && (
        <p className="rounded-xl bg-amber-100 p-4 text-amber-900">
          <strong>Registro incompleto:</strong> falta cargar el DNI.
        </p>
      )}

      <section className="rounded-2xl bg-white p-5 text-neutral-900">
        <h2 className="mb-3 text-lg font-bold">Datos</h2>
        <dl className="space-y-3">
          <DetailRow label="Teléfono" value={formatPhone(member.phone)} />
          <DetailRow label="DNI" value={member.dni} />
          <DetailRow label="Email" value={member.email} />
          <DetailRow label="Nacimiento" value={member.birthDate && formatDate(member.birthDate)} />
          <DetailRow label="Fecha de alta" value={formatDate(member.joinedAt)} />
          <DetailRow label="Notas" value={member.notes} />
        </dl>
      </section>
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
