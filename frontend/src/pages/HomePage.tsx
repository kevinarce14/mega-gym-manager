import { Link } from 'react-router'
import { useSession } from '../auth/useSession'

/** Provisorio: el panel con contadores y recordatorios se hace en la Etapa 7. */
export function HomePage() {
  const { session } = useSession()

  return (
    <>
      <h1 className="text-2xl font-bold">¡Hola, {session?.username}!</h1>
      <Link
        to="/pagos/nuevo"
        className="mt-4 flex min-h-16 items-center justify-center rounded-xl bg-brand-orange text-xl font-bold text-brand-black"
      >
        Registrar pago
      </Link>
      <p className="mt-6 text-neutral-400">Acá va a estar el panel con los vencimientos y recordatorios.</p>
    </>
  )
}
