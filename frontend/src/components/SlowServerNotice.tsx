import { useIsFetching, useIsMutating } from '@tanstack/react-query'
import { useEffect, useState } from 'react'

const SLOW_AFTER = 5000

/** En el plan gratis el servidor se apaga si no se usa, y prenderlo tarda: explica la espera. */
export function SlowServerNotice() {
  const isWaiting = useIsFetching() + useIsMutating() > 0
  return isWaiting ? <DelayedNotice /> : null
}

function DelayedNotice() {
  const [isSlow, setIsSlow] = useState(false)

  useEffect(() => {
    const timer = setTimeout(() => setIsSlow(true), SLOW_AFTER)
    return () => clearTimeout(timer)
  }, [])

  if (!isSlow) return null
  return (
    <p
      role="status"
      className="fixed inset-x-4 top-20 z-20 mx-auto max-w-md rounded-xl bg-amber-100 p-3 text-center text-amber-900 shadow-xl"
    >
      El servidor se está despertando. Puede tardar un par de minutos…
    </p>
  )
}
