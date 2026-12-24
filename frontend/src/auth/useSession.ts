import { useSyncExternalStore } from 'react'
import { getSessionState, subscribeToSession } from './session'

/** Conecta la sesión con React: el componente se vuelve a dibujar cuando se inicia o se cierra sesión. */
export function useSession() {
  return useSyncExternalStore(subscribeToSession, getSessionState)
}
