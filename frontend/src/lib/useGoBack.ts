import { useLocation, useNavigate } from 'react-router'

/**
 * Vuelve a la pantalla anterior tal como estaba (por ejemplo, la lista con su búsqueda).
 * Si se entró directo por la URL no hay pantalla anterior, y va a "fallback".
 */
export function useGoBack(fallback: string) {
  const navigate = useNavigate()
  const cameFromApp = useLocation().key !== 'default'

  return () => {
    if (cameFromApp) void navigate(-1)
    else void navigate(fallback, { replace: true })
  }
}
