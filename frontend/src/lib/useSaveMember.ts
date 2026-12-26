import { useQueryClient } from '@tanstack/react-query'
import { ApiError } from '../api/client'
import {
  createMember,
  deleteMemberPhoto,
  updateMember,
  uploadMemberPhoto,
  type Member,
  type MemberInput,
} from '../api/members'
import type { PhotoChange } from '../components/PhotoField'

/** Guarda un socio y su foto, y deja la caché al día. Lo comparten el alta y la edición. */
export function useSaveMember() {
  const queryClient = useQueryClient()

  function refresh(member: Member) {
    // El backend devuelve la ficha actualizada: se guarda en la caché sin volver a pedirla.
    queryClient.setQueryData(['members', 'detail', String(member.id)], member)
    void queryClient.invalidateQueries({ queryKey: ['members', 'list'] })
    void queryClient.invalidateQueries({ queryKey: ['members', 'reports'] })
    // Los recordatorios llevan el nombre y el teléfono: se descartan para no escribirle al número viejo.
    queryClient.removeQueries({ queryKey: ['members', 'reminders'] })
    queryClient.removeQueries({ queryKey: ['members', 'dashboard'] })
  }

  /** Sin id, lo registra; con id, lo edita. */
  async function saveMember(id: number | undefined, input: MemberInput) {
    const member = await (id === undefined ? createMember(input) : updateMember(id, input))
    refresh(member)
    // Si retiró su consentimiento, el backend ya borró la foto.
    if (!member.hasPhoto) queryClient.removeQueries({ queryKey: ['member-photo', member.id] })
    return member
  }

  /** Va después de saveMember(): el backend exige que el consentimiento ya esté guardado. */
  async function savePhoto(member: Member, change: PhotoChange) {
    if (change === undefined || !member.photoConsent) return member
    try {
      await (change ? uploadMemberPhoto(member.id, change) : deleteMemberPhoto(member.id))
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      throw new ApiError(error.status, `Los datos se guardaron, pero la foto no. ${error.message}`)
    }
    const photoKey = ['member-photo', member.id]
    if (change) queryClient.setQueryData(photoKey, change)
    else queryClient.removeQueries({ queryKey: photoKey })
    const updated = { ...member, hasPhoto: change !== null }
    refresh(updated)
    return updated
  }

  return { saveMember, savePhoto }
}
