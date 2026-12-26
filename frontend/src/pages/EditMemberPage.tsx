import { useParams } from 'react-router'
import type { MemberInput } from '../api/members'
import { BackLink } from '../components/BackLink'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberForm } from '../components/MemberForm'
import type { PhotoChange } from '../components/PhotoField'
import { useGoBack } from '../lib/useGoBack'
import { useMember } from '../lib/useMember'
import { useSaveMember } from '../lib/useSaveMember'

export function EditMemberPage() {
  const { id = '' } = useParams()
  const memberQuery = useMember(id)
  const { saveMember, savePhoto } = useSaveMember()
  const goBack = useGoBack(`/socios/${id}`)

  async function handleSubmit(input: MemberInput, photo: PhotoChange) {
    await savePhoto(await saveMember(Number(id), input), photo)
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
