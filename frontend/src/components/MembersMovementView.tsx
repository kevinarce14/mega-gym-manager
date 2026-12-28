import { Link } from 'react-router'
import type { MembersMovementReport, Movement } from '../api/reports'
import { formatDate } from '../lib/format'

/**
 * Altas y bajas del mes. "Volvieron" aparece solo si hubo alguno.
 * "Sin pagos" explica por qué un alta puede no figurar en la caja, y avisa a quién falta cobrarle.
 */
export function MembersMovementView({ report }: { report: MembersMovementReport }) {
  return (
    <div className="space-y-4">
      <MovementGroup title="Altas" emptyText="No hubo altas." movements={report.joined} showNeverPaid />
      {report.returned.length > 0 && <MovementGroup title="Volvieron" movements={report.returned} />}
      <MovementGroup title="Bajas" emptyText="No hubo bajas." movements={report.left} />
    </div>
  )
}

type MovementGroupProps = {
  title: string
  emptyText?: string
  movements: Movement[]
  showNeverPaid?: boolean
}

function MovementGroup({ title, emptyText, movements, showNeverPaid = false }: MovementGroupProps) {
  return (
    <section aria-label={title} className="rounded-2xl bg-white p-5 text-neutral-900">
      <h2 className="flex items-baseline justify-between text-lg font-bold">
        {title} <span className="text-3xl">{movements.length}</span>
      </h2>
      {movements.length === 0 && <p className="mt-1 text-neutral-600">{emptyText}</p>}
      <ul className="mt-2 divide-y divide-neutral-200">
        {movements.map((movement) => {
          const name = `${movement.lastName}, ${movement.firstName}`
          return (
            <li key={`${movement.memberId}-${movement.date}`} className="flex min-h-12 items-center justify-between gap-3">
              <span className="flex min-w-0 flex-wrap items-center gap-x-2">
                {movement.active ? (
                  <Link to={`/socios/${movement.memberId}`} className="min-w-0 py-3 font-medium break-words underline">
                    {name}
                  </Link>
                ) : (
                  <span className="min-w-0 py-3 font-medium break-words">{name}</span>
                )}
                {showNeverPaid && movement.neverPaid && (
                  <span className="rounded-full border border-status-expired px-2 text-sm font-semibold text-status-expired">
                    Sin pagos
                  </span>
                )}
              </span>
              <span className="shrink-0 text-neutral-600">{formatDate(movement.date)}</span>
            </li>
          )
        })}
      </ul>
    </section>
  )
}
