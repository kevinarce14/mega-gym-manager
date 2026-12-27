import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import { reactivateMember, type Member, type MemberInput } from '../api/members'
import { BackLink } from '../components/BackLink'
import { MemberForm } from '../components/MemberForm'
import type { PhotoChange } from '../components/PhotoField'
import type { MemberDraft } from '../lib/memberDraft'
import { useSaveMember } from '../lib/useSaveMember'

export function NewMemberPage() {
  const navigate = useNavigate()
  // Desde "Registrar pago" llega lo que se había buscado, para no escribirlo de nuevo.
  const draft = (useLocation().state as { draft?: MemberDraft } | null)?.draft
  const queryClient = useQueryClient()
  // Si el DNI es de un socio dado de baja, su id: se ofrece reactivarlo.
  const [inactiveMemberId, setInactiveMemberId] = useState<number>()
  // Ya quedó registrado pero falló la foto: al reintentar se edita, para no registrarlo dos veces.
  const [created, setCreated] = useState<Member>()
  const { saveMember, savePhoto } = useSaveMember()

  function openPayment(member: Member) {
    queryClient.setQueryData(['members', 'detail', String(member.id)], member)
    // La lista guardada en caché quedó vieja: se vuelve a pedir la próxima vez que se muestre.
    void queryClient.invalidateQueries({ queryKey: ['members', 'list'] })
    // replace: "Volver" lleva a la pantalla anterior y no al formulario ya enviado.
    // El alta normal incluye el primer pago. Si todavía no paga, con "Volver" se sale sin registrarlo.
    void navigate(`/socios/${member.id}/pago`, { replace: true })
  }

  const reactivation = useMutation({ mutationFn: reactivateMember, onSuccess: openPayment })

  async function handleSubmit(input: MemberInput, photo: PhotoChange) {
    setInactiveMemberId(undefined)
    reactivation.reset()
    try {
      const member = await saveMember(created?.id, input)
      setCreated(member)
      openPayment(await savePhoto(member, photo))
    } catch (error) {
      if (error instanceof ApiError) setInactiveMemberId(error.inactiveMemberId)
      throw error // el formulario muestra el mensaje
    }
  }

  return (
    <>
      <BackLink to="/socios" />
      <h1 className="mb-4 text-2xl font-bold">Nuevo socio</h1>
      <MemberForm
        draft={draft}
        submitLabel="Registrar socio"
        onSubmit={handleSubmit}
        errorAction={
          created ? (
            <button
              type="button"
              onClick={() => openPayment(created)}
              className="mt-3 min-h-12 w-full rounded-xl bg-brand-black font-bold text-white"
            >
              Seguir sin la foto
            </button>
          ) : inactiveMemberId !== undefined && (
            <>
              <p className="mt-2">
                Al reactivarlo recupera sus datos y pagos anteriores. Después revisá si cambió el teléfono.
              </p>
              {reactivation.isError && <p className="mt-2 font-bold">{reactivation.error.message}</p>}
              <button
                type="button"
                onClick={() => reactivation.mutate(inactiveMemberId)}
                disabled={reactivation.isPending}
                className="mt-3 min-h-12 w-full rounded-xl bg-brand-black font-bold text-white disabled:opacity-60"
              >
                {reactivation.isPending ? 'Reactivando…' : 'Reactivar socio'}
              </button>
            </>
          )
        }
      />
    </>
  )
}
