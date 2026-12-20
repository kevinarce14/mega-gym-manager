import { useEffect, useState } from 'react'
import { fetchHealth, type HealthResponse } from './api/health'

type CheckState =
  | { kind: 'loading' }
  | { kind: 'done'; data: HealthResponse }
  | { kind: 'error'; message: string }

function formatDateTime(iso: string) {
  return new Date(iso).toLocaleString('es-AR', {
    timeZone: 'America/Argentina/Buenos_Aires',
    dateStyle: 'short',
    timeStyle: 'medium',
  })
}

// Consulta el backend y devuelve el nuevo estado de la pantalla (nunca lanza error).
async function runCheck(): Promise<CheckState> {
  try {
    return { kind: 'done', data: await fetchHealth() }
  } catch (error) {
    return { kind: 'error', message: (error as Error).message }
  }
}

export default function App() {
  const [state, setState] = useState<CheckState>({ kind: 'loading' })

  // Al montar: el estado ya arranca en "loading", solo falta consultar.
  // "ignore" evita actualizar el estado si el componente se desmontó antes de la respuesta.
  useEffect(() => {
    let ignore = false
    void runCheck().then((next) => {
      if (!ignore) setState(next)
    })
    return () => {
      ignore = true
    }
  }, [])

  function handleRetry() {
    setState({ kind: 'loading' })
    void runCheck().then(setState)
  }

  const isUp = state.kind === 'done' && state.data.status === 'UP'

  return (
    <div className="flex min-h-dvh flex-col">
      <header className="border-b-4 border-brand-orange bg-brand-black px-4 py-4">
        <h1 className="text-3xl font-black tracking-tight">
          MEGA <span className="text-brand-orange">GYM</span>
        </h1>
        <p className="text-sm text-neutral-400">Gestión de socios y cuotas</p>
      </header>

      <main className="mx-auto w-full max-w-md flex-1 px-4 py-6">
        <section className="rounded-2xl bg-white p-5 text-neutral-900 shadow-lg">
          <h2 className="mb-4 text-lg font-bold">Estado del sistema</h2>

          {state.kind === 'loading' && <p className="text-neutral-500">Verificando…</p>}

          {state.kind === 'error' && (
            <StatusRow label="Servidor" ok={false} value={state.message} />
          )}

          {state.kind === 'done' && (
            <dl className="space-y-3">
              <StatusRow label="Servidor" ok value="En línea" />
              <StatusRow label="Base de datos" ok={isUp} value={state.data.database} />
              <InfoRow label="Versión del esquema" value={state.data.schemaVersion ?? '—'} />
              <InfoRow label="Hora del servidor" value={formatDateTime(state.data.serverTime)} />
            </dl>
          )}
        </section>

        <button
          type="button"
          onClick={handleRetry}
          disabled={state.kind === 'loading'}
          className="mt-6 min-h-14 w-full rounded-xl bg-brand-orange text-lg font-bold text-white transition hover:bg-brand-orange-dark active:scale-[0.98] disabled:opacity-60"
        >
          Volver a verificar
        </button>
      </main>
    </div>
  )
}

function StatusRow({ label, ok, value }: { label: string; ok: boolean; value: string }) {
  return (
    <div className="flex items-start justify-between gap-4">
      <dt className="font-medium">{label}</dt>
      <dd className="flex items-center gap-2 text-right">
        <span
          className={`inline-block size-3 shrink-0 rounded-full ${ok ? 'bg-status-active' : 'bg-status-expired'}`}
          aria-hidden
        />
        <span>{value}</span>
      </dd>
    </div>
  )
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-start justify-between gap-4">
      <dt className="font-medium">{label}</dt>
      <dd className="text-right text-neutral-600">{value}</dd>
    </div>
  )
}
