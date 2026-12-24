import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { fetchMembers } from '../api/members'
import { BackLink } from '../components/BackLink'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberList } from '../components/MemberList'
import { MemberSearchInput } from '../components/MemberSearchInput'
import { useDebouncedValue } from '../lib/useDebouncedValue'

/** Primer paso de "Registrar pago" desde el inicio: elegir quién paga. */
export function PickMemberPage() {
  const [search, setSearch] = useState('')
  const filters = { search: useDebouncedValue(search.trim()) }
  const membersQuery = useQuery({
    queryKey: ['members', 'list', filters],
    queryFn: ({ signal }) => fetchMembers(filters, signal),
    placeholderData: keepPreviousData,
  })

  return (
    <>
      <BackLink to="/" />
      <h1 className="text-2xl font-bold">¿Quién paga?</h1>
      <MemberSearchInput value={search} onChange={setSearch} />
      <div className="mt-4">
        {membersQuery.isPending && <p className="text-neutral-400">Cargando socios…</p>}
        {membersQuery.isError && (
          <ErrorMessage error={membersQuery.error} onRetry={() => void membersQuery.refetch()} />
        )}
        {membersQuery.isSuccess && (
          <MemberList
            members={membersQuery.data}
            linkTo={(member) => `/socios/${member.id}/pago`}
            isFiltered={Boolean(filters.search)}
          />
        )}
      </div>
    </>
  )
}
