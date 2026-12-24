import { Navigate, Outlet, useLocation } from 'react-router'
import { useSession } from './useSession'

/**
 * Deja pasar solo si hay sesión; si no, manda al login y recuerda a qué pantalla se quería entrar.
 * Es una comodidad de la interfaz, como un guard: la protección real está en el backend.
 */
export function ProtectedRoute() {
  const { session } = useSession()
  const location = useLocation()

  if (!session) return <Navigate to="/login" replace state={{ from: location }} />
  return <Outlet />
}
