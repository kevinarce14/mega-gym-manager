import { useSession } from '../auth/useSession'

/** Provisorio: el panel con contadores y recordatorios se hace en la Etapa 7. */
export function HomePage() {
  const { session } = useSession()

  return (
    <>
      <h1 className="text-2xl font-bold">¡Hola, {session?.username}!</h1>
      <p className="mt-2 text-neutral-400">Acá va a estar el panel con los vencimientos y recordatorios.</p>
    </>
  )
}
