import { useRegisterSW } from 'virtual:pwa-register/react'

const ONE_HOUR = 60 * 60 * 1000

/**
 * Registra el service worker y avisa cuando hay una versión nueva. No actualiza solo: recargar la
 * página en medio de un pago haría perder lo escrito.
 */
export function UpdateNotice() {
  const {
    needRefresh: [needsRefresh, setNeedsRefresh],
    updateServiceWorker,
  } = useRegisterSW({
    onRegisteredSW(_url, registration) {
      // La app instalada puede quedar abierta varios días: cada tanto busca si hay otra versión.
      if (registration) setInterval(() => void registration.update().catch(() => {}), ONE_HOUR)
    },
  })

  if (!needsRefresh) return null
  return (
    <div
      role="status"
      className="fixed inset-x-4 bottom-24 z-20 mx-auto max-w-md rounded-2xl border-2 border-brand-orange bg-brand-surface p-4 text-white shadow-xl"
    >
      <p className="font-bold">Hay una versión nueva de la app.</p>
      <div className="mt-3 flex gap-3">
        <button
          type="button"
          onClick={() => setNeedsRefresh(false)}
          className="min-h-12 flex-1 rounded-xl border border-neutral-400 font-bold"
        >
          Después
        </button>
        <button
          type="button"
          onClick={() => void updateServiceWorker()}
          className="min-h-12 flex-1 rounded-xl bg-brand-orange font-bold text-brand-black"
        >
          Actualizar
        </button>
      </div>
    </div>
  )
}
