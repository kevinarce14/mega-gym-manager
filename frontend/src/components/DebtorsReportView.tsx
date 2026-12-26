import { Link } from 'react-router'
import type { DebtorsReport } from '../api/reports'
import { formatMoney } from '../lib/format'
import { MemberAvatar } from './MemberAvatar'
import { MemberBadges } from './MemberBadges'

function overdueText(days: number | null) {
  if (days === null) return 'Sin pagos registrados'
  if (days === 0) return 'Cuota vigente'
  return days === 1 ? '1 día de atraso' : `${days} días de atraso`
}

/** Morosos, primero los más atrasados. Tocar uno abre su ficha, donde se cobra o se le avisa. */
export function DebtorsReportView({ report }: { report: DebtorsReport }) {
  if (report.debtors.length === 0) {
    return <p className="text-neutral-400">No hay socios vencidos ni con deuda.</p>
  }

  return (
    <section aria-label="Morosos">
      <div className="mb-4 rounded-2xl bg-white p-5 text-neutral-900">
        <p className="font-medium text-neutral-600">Saldos pendientes</p>
        <p className="text-4xl font-bold break-words">{formatMoney(report.totalBalance)}</p>
        <p className="mt-1 text-neutral-600">
          {report.debtors.length === 1 ? '1 socio' : `${report.debtors.length} socios`} con la cuota vencida o con
          deuda
        </p>
      </div>
      <ul className="space-y-3">
        {report.debtors.map(({ member, daysOverdue }) => (
          <li key={member.id}>
            <Link
              to={`/socios/${member.id}`}
              className="flex items-center gap-4 rounded-2xl bg-white p-3 text-neutral-900 active:bg-neutral-200"
            >
              <MemberAvatar firstName={member.firstName} lastName={member.lastName} />
              <span className="min-w-0 flex-1 space-y-1">
                <span className="block text-lg leading-tight font-bold break-words">
                  {member.lastName}, {member.firstName}
                </span>
                <span className="block text-sm text-neutral-600">{overdueText(daysOverdue)}</span>
                {member.billing.balance > 0 && (
                  <span className="block font-bold">Debe {formatMoney(member.billing.balance)}</span>
                )}
                <MemberBadges billing={member.billing} incomplete={false} />
              </span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}
