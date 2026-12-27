import { QueryClient } from '@tanstack/react-query'
import { getSessionState, subscribeToSession } from '../auth/session'
import { ApiError } from './client'

export const queryClient = new QueryClient({
  defaultOptions: {
    // "always": sin internet, TanStack Query dejaría todo en pausa ("Guardando…" para siempre). Así el
    // pedido falla enseguida y se muestra el aviso de que no hay conexión.
    mutations: { networkMode: 'always' },
    queries: {
      networkMode: 'always',
      refetchOnReconnect: true, // con "always" viene apagado
      staleTime: 30_000,
      // Reintenta si falló la conexión o el servidor (Neon puede tardar en despertar),
      // pero no los 4xx: repetir un 401 o un 404 da el mismo resultado.
      retry: (failureCount, error) =>
        failureCount < 2 && !(error instanceof ApiError && error.status >= 400 && error.status < 500),
    },
  },
})

// Al cerrar sesión se borran de la memoria los datos de los socios.
subscribeToSession(() => {
  if (!getSessionState().session) queryClient.clear()
})
