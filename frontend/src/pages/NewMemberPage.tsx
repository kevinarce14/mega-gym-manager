import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import { createMember, reactivateMember, type Member, type MemberInput } from '../api/members'
import { BackLink } from '../components/BackLink'
import { MemberForm } from '../components/MemberForm'
import type { MemberDraft } from '../lib/memberDraft'
import { useMemberCache } from '../lib/useMemberCache'

export function NewMemberPage() {
  const navigate = useNavigate()
  // Desde "Registrar pago" llega lo que se había buscado, para no escribirlo de nuevo.
  const draft = (useLocation().state as { draft?: MemberDraft } | null)?.draft
  // Si el DNI es de un socio dado de baja, su id: se ofrece reactivarlo.
  const [inactiveMemberId, setInactiveMemberId] = useState<number>()
  const refresh = useMemberCache()

  /** Datos → permiso y foto → pago. Quien vuelve y ya tiene foto con permiso pasa directo al pago. */
  function openNextStep(member: Member) {
    refresh(member)
    const hasPhotoReady = member.hasPhoto && member.photoConsent?.accepted
    // replace: "Volver" lleva a la pantalla anterior y no al formulario ya enviado.
    // El alta normal incluye el primer pago. Si todavía no paga, con "Volver" se sale sin registrarlo.
    if (hasPhotoReady) void navigate(`/socios/${member.id}/pago`, { replace: true })
    else void navigate(`/socios/${member.id}/foto`, { replace: true, state: { toPayment: true } })
  }

  const reactivation = useMutation({ mutationFn: reactivateMember, onSuccess: openNextStep })

  async function handleSubmit(input: MemberInput) {
    setInactiveMemberId(undefined)
    reactivation.reset()
    try {
      openNextStep(await createMember(input))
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
          inactiveMemberId !== undefined && (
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
