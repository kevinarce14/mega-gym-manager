import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { fetchDashboard } from '../api/dashboard'
import { useIsAdmin } from '../auth/useIsAdmin'
import { useSession } from '../auth/useSession'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberCounters } from '../components/MemberCounters'
import { TodayReminders } from '../components/TodayReminders'
import { capitalize } from '../lib/format'

export function HomePage() {
  const { session } = useSession()
  const isAdmin = useIsAdmin()
  const dashboardQuery = useQuery({
    // Empieza con "members" para que se actualice junto con los socios al registrar o anular un pago.
    queryKey: ['members', 'dashboard'],
    queryFn: ({ signal }) => fetchDashboard(signal),
    // Cada vez que se abre el inicio se piden los números de nuevo; mientras, se ven los anteriores.
    staleTime: 0,
  })

  return (
    <>
      <h1 className="text-2xl font-bold">¡Hola, {capitalize(session?.name ?? session?.username ?? '')}!</h1>
      <Link
        to="/pagos/nuevo"
        className="mt-4 flex min-h-16 items-center justify-center rounded-xl bg-brand-orange text-xl font-bold text-brand-black"
      >
        Registrar pago
      </Link>
      {/* Son menos frecuentes: van chicos, para no competir con el botón principal. */}
      <div className="mt-1 flex justify-center gap-6">
        <Link
          to="/pagos/dia"
          className="inline-flex min-h-11 items-center px-3 text-sm font-medium text-neutral-300 underline"
        >
          Día suelto
        </Link>
        <Link
          to="/pagos/bebida"
          className="inline-flex min-h-11 items-center px-3 text-sm font-medium text-neutral-300 underline"
        >
          Bebida
        </Link>
      </div>
      <div className="mt-4">
        {dashboardQuery.isPending && <p className="text-neutral-400">Cargando panel…</p>}
        {dashboardQuery.isError && (
          <ErrorMessage error={dashboardQuery.error} onRetry={() => void dashboardQuery.refetch()} />
        )}
        {dashboardQuery.data && (
          <>
            <MemberCounters counts={dashboardQuery.data.members} />
            {/* Salen del WhatsApp del dueño: los empleados no los ven. */}
            {isAdmin && <TodayReminders reminders={dashboardQuery.data.reminders} />}
          </>
        )}
      </div>
    </>
  )
}
