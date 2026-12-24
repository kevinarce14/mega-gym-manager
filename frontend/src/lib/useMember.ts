import { useQuery } from '@tanstack/react-query'
import { fetchMember } from '../api/members'

/** Ficha de un socio. La comparten la pantalla de la ficha y la de edición (misma caché). */
export function useMember(id: string) {
  return useQuery({
    queryKey: ['members', 'detail', id],
    queryFn: ({ signal }) => fetchMember(id, signal),
  })
}
