import { useEffect, useState } from 'react'

/** Devuelve el valor recién cuando deja de cambiar: así se busca al terminar de escribir y no en cada letra. */
export function useDebouncedValue<T>(value: T, delayMs = 250) {
  const [debounced, setDebounced] = useState(value)

  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delayMs)
    return () => clearTimeout(timer)
  }, [value, delayMs])

  return debounced
}
