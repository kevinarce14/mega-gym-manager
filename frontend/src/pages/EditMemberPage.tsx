import { useQueryClient } from '@tanstack/react-query'
import { useParams } from 'react-router'
import { updateMember, type MemberInput } from '../api/members'
import { BackLink } from '../components/BackLink'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberForm } from '../components/MemberForm'
import { useGoBack } from '../lib/useGoBack'
import { useMember } from '../lib/useMember'

export function EditMemberPage() {
  const { id = '' } = useParams()
  const memberQuery = useMember(id)
  const queryClient = useQueryClient()
  const goBack = useGoBack(`/socios/${id}`)

  async function handleSubmit(input: MemberInput) {
    const updated = await updateMember(Number(id), input)
    // El backend devuelve la ficha actualizada: se guarda en la caché sin volver a pedirla.
    queryClient.setQueryData(['members', 'detail', id], updated)
    void queryClient.invalidateQueries({ queryKey: ['members', 'list'] })
    // Los recordatorios llevan el nombre y el teléfono: se descartan para no escribirle al número viejo.
    queryClient.removeQueries({ queryKey: ['members', 'reminders'] })
    queryClient.removeQueries({ queryKey: ['members', 'dashboard'] })
    goBack()
  }

  return (
    <>
      <BackLink to={`/socios/${id}`} />
      <h1 className="mb-4 text-2xl font-bold">Editar socio</h1>
      {memberQuery.isPending && <p className="text-neutral-400">Cargando ficha…</p>}
      {memberQuery.isError && (
        <ErrorMessage error={memberQuery.error} onRetry={() => void memberQuery.refetch()} />
      )}
      {memberQuery.isSuccess && (
        <MemberForm member={memberQuery.data} submitLabel="Guardar cambios" onSubmit={handleSubmit} />
      )}
    </>
  )
}
