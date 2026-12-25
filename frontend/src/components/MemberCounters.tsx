import { Link } from 'react-router'
import type { MemberCounts } from '../api/dashboard'

// "filter" es la clave del filtro en la pantalla Socios (/socios?filtro=vencidos).
const MAIN: { key: keyof MemberCounts; label: string; filter: string; barClass: string }[] = [
  { key: 'upToDate', label: 'Al día', filter: 'al-dia', barClass: 'bg-status-active' },
  { key: 'dueSoon', label: 'Por vencer', filter: 'por-vencer', barClass: 'bg-status-expiring' },
  { key: 'overdue', label: 'Vencidos', filter: 'vencidos', barClass: 'bg-status-expired' },
  // A rayas: también es rojo, pero la deuda es una etiqueta y no un estado.
  {
    key: 'withDebt',
    label: 'Con deuda',
    filter: 'con-deuda',
    barClass: 'bg-[repeating-linear-gradient(0deg,var(--color-status-expired)_0_6px,white_6px_10px)]',
  },
]

const SECONDARY: { key: keyof MemberCounts; label: string; filter: string }[] = [
  { key: 'inactive', label: 'Inactivos', filter: 'inactivos' },
  { key: 'incomplete', label: 'Registro incompleto', filter: 'incompletos' },
]

/** Contadores del panel. Cada uno abre la lista de socios con ese filtro. */
export function MemberCounters({ counts }: { counts: MemberCounts }) {
  return (
    <section aria-label="Resumen de socios" className="space-y-3">
      <ul className="grid grid-cols-2 gap-3">
        {MAIN.map(({ key, label, filter, barClass }) => (
          <li key={key}>
            <Link
              to={`/socios?filtro=${filter}`}
              className="flex h-full overflow-hidden rounded-2xl bg-white text-neutral-900 active:bg-neutral-200"
            >
              <span aria-hidden className={`w-2 shrink-0 ${barClass}`} />
              <span className="p-4">
                <span className="block text-4xl leading-none font-bold">{counts[key]}</span>{' '}
                <span className="mt-2 block font-medium text-neutral-600">{label}</span>
              </span>
            </Link>
          </li>
        ))}
      </ul>
      <ul className="grid grid-cols-2 gap-3">
        {SECONDARY.map(({ key, label, filter }) => (
          <li key={key}>
            <Link
              to={`/socios?filtro=${filter}`}
              className="flex h-full min-h-12 items-center justify-between gap-2 rounded-xl bg-brand-surface px-4 py-2 text-neutral-300"
            >
              <span>{label}</span> <span className="text-lg font-bold text-white">{counts[key]}</span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  )
}
