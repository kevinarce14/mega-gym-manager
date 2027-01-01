import { useQuery, type QueryKey } from '@tanstack/react-query'
import { useEffect, useState } from 'react'

const DURATION = 15 * 60 * 1000 // la misma que ConsentLinkService e InvitationService en el backend

/** Pide el código de un QR y avisa cuando vence. Lo usan el permiso de la foto y el alta de empleados. */
export function useQrCode<T extends { token: string }>(queryKey: QueryKey, queryFn: () => Promise<T>) {
  const [isExpired, setIsExpired] = useState(false)
  // Es una consulta y no una mutación para que se pida una sola vez: dos pedidos juntos se anularían entre sí.
  const { data, error, dataUpdatedAt, refetch, isFetching } = useQuery({
    queryKey,
    queryFn,
    staleTime: Infinity,
    gcTime: 0, // al salir se olvida: la próxima vez se genera otro
    retry: false,
  })

  useEffect(() => {
    if (!data) return
    const timer = setTimeout(() => setIsExpired(true), DURATION)
    return () => clearTimeout(timer)
  }, [data, dataUpdatedAt])

  async function renew() {
    await refetch()
    setIsExpired(false)
  }

  return { data, error, isExpired, isFetching, renew }
}
