import { useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router'
import { createMember, type MemberInput } from '../api/members'
import { BackLink } from '../components/BackLink'
import { MemberForm } from '../components/MemberForm'

export function NewMemberPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  async function handleSubmit(input: MemberInput) {
    const member = await createMember(input)
    // La lista guardada en caché quedó vieja: se vuelve a pedir la próxima vez que se muestre.
    void queryClient.invalidateQueries({ queryKey: ['members', 'list'] })
    // replace: "Volver" lleva a la lista y no al formulario ya enviado.
    // Etapa 6: después del alta, llevar directo a "Registrar pago".
    void navigate(`/socios/${member.id}`, { replace: true })
  }

  return (
    <>
      <BackLink to="/socios" />
      <h1 className="mb-4 text-2xl font-bold">Nuevo socio</h1>
      <MemberForm submitLabel="Registrar socio" onSubmit={handleSubmit} />
    </>
  )
}
