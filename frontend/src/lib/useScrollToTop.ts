import { useEffect } from 'react'
import { useLocation, useNavigationType } from 'react-router'

/** Cada pantalla nueva empieza desde arriba. Con "atrás" no hace nada: el navegador vuelve a donde estaba. */
export function useScrollToTop() {
  const { pathname } = useLocation()
  const navigationType = useNavigationType()

  useEffect(() => {
    if (navigationType !== 'POP') document.documentElement.scrollTop = 0
  }, [pathname, navigationType])
}
