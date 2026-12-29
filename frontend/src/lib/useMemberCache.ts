import { useQueryClient } from '@tanstack/react-query'
import type { Member } from '../api/members'

/** Deja la caché al día después de cambiar los datos o la foto de un socio. */
export function useMemberCache() {
  const queryClient = useQueryClient()

  return function refresh(member: Member) {
    // Se guarda la ficha actualizada sin volver a pedirla.
    queryClient.setQueryData(['members', 'detail', String(member.id)], member)
    void queryClient.invalidateQueries({ queryKey: ['members', 'list'] })
    void queryClient.invalidateQueries({ queryKey: ['members', 'reports'] })
    // Los recordatorios llevan el nombre y el teléfono: se descartan para no escribirle al número viejo.
    queryClient.removeQueries({ queryKey: ['members', 'reminders'] })
    queryClient.removeQueries({ queryKey: ['members', 'dashboard'] })
    if (!member.hasPhoto) queryClient.removeQueries({ queryKey: ['member-photo', member.id] })
  }
}
