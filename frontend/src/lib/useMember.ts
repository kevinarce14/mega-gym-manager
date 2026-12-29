import { useQuery } from '@tanstack/react-query'
import { fetchMember } from '../api/members'

/**
 * Ficha de un socio. La comparten todas las pantallas que la usan (misma caché).
 * Con pollEvery, la vuelve a pedir cada tantos milisegundos.
 */
export function useMember(id: string, pollEvery?: number) {
  return useQuery({
    queryKey: ['members', 'detail', id],
    queryFn: ({ signal }) => fetchMember(id, signal),
    refetchInterval: pollEvery,
  })
}
