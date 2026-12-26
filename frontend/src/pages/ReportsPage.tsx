import { useQuery, type UseQueryResult } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { useSearchParams } from 'react-router'
import { fetchCashReport, fetchDebtorsReport, fetchMembersMovement } from '../api/reports'
import { CashReportView } from '../components/CashReportView'
import { DebtorsReportView } from '../components/DebtorsReportView'
import { ErrorMessage } from '../components/ErrorMessage'
import { MembersMovementView } from '../components/MembersMovementView'
import { MonthPicker } from '../components/MonthPicker'
import { currentMonth, isMonth } from '../lib/month'

const REPORTS = [
  { key: 'caja', label: 'Caja' },
  { key: 'morosos', label: 'Morosos' },
  { key: 'movimientos', label: 'Altas y bajas' },
]

export function ReportsPage() {
  // El reporte y el mes van en la URL (/reportes?ver=caja&mes=2026-12): al volver de una ficha queda igual.
  const [searchParams, setSearchParams] = useSearchParams()
  const selected = REPORTS.find(({ key }) => key === searchParams.get('ver'))?.key ?? 'caja'
  const requestedMonth = searchParams.get('mes')
  const month = isMonth(requestedMonth) && requestedMonth <= currentMonth() ? requestedMonth : currentMonth()

  function show(report: string, reportMonth: string) {
    setSearchParams({ ver: report, mes: reportMonth }, { replace: true })
  }

  return (
    <>
      <h1 className="text-2xl font-bold">Reportes</h1>
      <div role="group" aria-label="Elegir reporte" className="-mx-4 mt-3 flex gap-2 overflow-x-auto px-4 pb-2">
        {REPORTS.map(({ key, label }) => (
          <button
            key={key}
            type="button"
            aria-pressed={key === selected}
            onClick={() => show(key, month)}
            className={`min-h-11 shrink-0 rounded-full px-4 font-medium ${key === selected ? 'bg-brand-orange text-brand-black' : 'bg-brand-surface text-neutral-300'}`}
          >
            {label}
          </button>
        ))}
      </div>

      <div className="mt-3 space-y-4">
        {/* Los morosos son los de hoy: no dependen del mes. */}
        {selected !== 'morosos' && <MonthPicker month={month} onChange={(next) => show(selected, next)} />}
        {selected === 'caja' && <CashSection month={month} />}
        {selected === 'morosos' && <DebtorsSection />}
        {selected === 'movimientos' && <MovementSection month={month} />}
      </div>
    </>
  )
}

// Las claves empiezan con "members" para que se actualicen al registrar o anular un pago.
// staleTime 0: cada vez que se abre un reporte se piden los datos de nuevo.

function CashSection({ month }: { month: string }) {
  const query = useQuery({
    queryKey: ['members', 'reports', 'cash', month],
    queryFn: ({ signal }) => fetchCashReport(month, signal),
    staleTime: 0,
  })
  return <QueryResult query={query}>{(report) => <CashReportView report={report} />}</QueryResult>
}

function DebtorsSection() {
  const query = useQuery({
    queryKey: ['members', 'reports', 'debtors'],
    queryFn: ({ signal }) => fetchDebtorsReport(signal),
    staleTime: 0,
  })
  return <QueryResult query={query}>{(report) => <DebtorsReportView report={report} />}</QueryResult>
}

function MovementSection({ month }: { month: string }) {
  const query = useQuery({
    queryKey: ['members', 'reports', 'movement', month],
    queryFn: ({ signal }) => fetchMembersMovement(month, signal),
    staleTime: 0,
  })
  return <QueryResult query={query}>{(report) => <MembersMovementView report={report} />}</QueryResult>
}

/** Carga, error o contenido: los tres reportes lo resuelven igual. */
function QueryResult<T>({ query, children }: { query: UseQueryResult<T>; children: (data: T) => ReactNode }) {
  if (query.isPending) return <p className="text-neutral-400">Cargando reporte…</p>
  if (query.isError) return <ErrorMessage error={query.error} onRetry={() => void query.refetch()} />
  return children(query.data)
}
