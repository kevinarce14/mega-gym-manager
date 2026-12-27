import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { fetchMembers } from '../api/members'
import { BackLink } from '../components/BackLink'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberList } from '../components/MemberList'
import { MemberSearchInput } from '../components/MemberSearchInput'
import { draftFromSearch } from '../lib/memberDraft'
import { useDebouncedValue } from '../lib/useDebouncedValue'

/** Primer paso de "Registrar pago" desde el inicio: elegir quién paga, o registrarlo si es nuevo. */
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
        {/* También si hay resultados: puede ser otra persona con un nombre parecido. */}
        {membersQuery.isSuccess && filters.search && (
          <section className="mt-6 rounded-2xl bg-brand-surface p-4">
            <p className="text-neutral-300">¿No está en la lista? Si es alguien nuevo, registralo y seguí con el pago.</p>
            <Link
              to="/socios/nuevo"
              state={{ draft: draftFromSearch(search) }}
              className="mt-3 flex min-h-14 items-center justify-center rounded-xl bg-brand-orange text-lg font-bold text-brand-black"
            >
              Registrar socio nuevo
            </Link>
          </section>
        )}
      </div>
    </>
  )
}
