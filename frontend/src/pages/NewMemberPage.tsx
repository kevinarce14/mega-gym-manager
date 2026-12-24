import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import { createMember, reactivateMember, type Member, type MemberInput } from '../api/members'
import { BackLink } from '../components/BackLink'
import { MemberForm } from '../components/MemberForm'

export function NewMemberPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  // Si el DNI es de un socio dado de baja, su id: se ofrece reactivarlo.
  const [inactiveMemberId, setInactiveMemberId] = useState<number>()

  function openPayment(member: Member) {
    queryClient.setQueryData(['members', 'detail', String(member.id)], member)
    // La lista guardada en caché quedó vieja: se vuelve a pedir la próxima vez que se muestre.
    void queryClient.invalidateQueries({ queryKey: ['members', 'list'] })
    // replace: "Volver" lleva a la lista y no al formulario ya enviado.
    // El alta normal incluye el primer pago. Si todavía no paga, con "Volver" se sale sin registrarlo.
    void navigate(`/socios/${member.id}/pago`, { replace: true })
  }

  const reactivation = useMutation({ mutationFn: reactivateMember, onSuccess: openPayment })

  async function handleSubmit(input: MemberInput) {
    setInactiveMemberId(undefined)
    reactivation.reset()
    try {
      openPayment(await createMember(input))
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
