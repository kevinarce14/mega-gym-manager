import { useSession } from './useSession'

/**
 * true para el dueño, false para un empleado. Sirve para no mostrar lo que no va a poder usar: quien
 * controla los permisos es el backend, que responde 403.
 *
 * Una sesión sin rol se guardó antes de que existieran los empleados, así que es del dueño.
 */
export function useIsAdmin() {
  return useSession().session?.role !== 'EMPLOYEE'
}
