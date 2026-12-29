import { useParams } from 'react-router'
import { updateMember, type MemberInput } from '../api/members'
import { BackLink } from '../components/BackLink'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberForm } from '../components/MemberForm'
import { useGoBack } from '../lib/useGoBack'
import { useMember } from '../lib/useMember'
import { useMemberCache } from '../lib/useMemberCache'

export function EditMemberPage() {
  const { id = '' } = useParams()
  const memberQuery = useMember(id)
  const refresh = useMemberCache()
  const goBack = useGoBack(`/socios/${id}`)

  async function handleSubmit(input: MemberInput) {
    refresh(await updateMember(Number(id), input))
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
