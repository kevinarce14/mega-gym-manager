import { Navigate, Outlet } from 'react-router'
import { useIsAdmin } from './useIsAdmin'

/** Pantallas del dueño. Si un empleado escribe la dirección a mano, va al inicio. */
export function AdminRoute() {
  return useIsAdmin() ? <Outlet /> : <Navigate to="/" replace />
}
