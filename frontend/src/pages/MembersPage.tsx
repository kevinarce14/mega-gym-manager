import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { fetchMembers, type MemberFilters, type MemberSummary } from '../api/members'
import { ErrorMessage } from '../components/ErrorMessage'
import { MemberAvatar } from '../components/MemberAvatar'
import { MemberBadges } from '../components/MemberBadges'
import { dueDateText } from '../lib/dueDateText'
import { useDebouncedValue } from '../lib/useDebouncedValue'

const FILTERS: { key: string; label: string; params: MemberFilters }[] = [
  { key: '', label: 'Todos', params: {} },
  { key: 'al-dia', label: 'Al día', params: { status: 'UP_TO_DATE' } },
  { key: 'por-vencer', label: 'Por vencer', params: { status: 'DUE_SOON' } },
  { key: 'vencidos', label: 'Vencidos', params: { status: 'OVERDUE' } },
  { key: 'con-deuda', label: 'Con deuda', params: { withDebt: true } },
  { key: 'inactivos', label: 'Inactivos', params: { status: 'INACTIVE' } },
  { key: 'incompletos', label: 'Registro incompleto', params: { incomplete: true } },
]

export function MembersPage() {
  // La búsqueda y el filtro se copian a la URL (/socios?buscar=ana&filtro=vencidos): al volver de una
  // ficha la lista queda como estaba, y el panel va a poder enlazar a un filtro.
  // El campo no lee directo de la URL porque React Router la actualiza con baja prioridad, y al
  // escribir rápido se perdían letras.
  const [searchParams, setSearchParams] = useSearchParams()
  const [search, setSearch] = useState(searchParams.get('buscar') ?? '')
  const [filterKey, setFilterKey] = useState(searchParams.get('filtro') ?? '')
  const filter = FILTERS.find(({ key }) => key === filterKey) ?? FILTERS[0]

  useEffect(() => {
    const next = new URLSearchParams()
    if (search) next.set('buscar', search)
    if (filterKey) next.set('filtro', filterKey)
    // replace: que "atrás" no recorra la búsqueda letra por letra.
    if (next.toString() !== searchParams.toString()) setSearchParams(next, { replace: true })
  }, [search, filterKey, searchParams, setSearchParams])

  const filters: MemberFilters = { ...filter.params, search: useDebouncedValue(search.trim()) }

  const membersQuery = useQuery({
    // La clave identifica cada resultado en la caché: si cambian los filtros, es otra consulta.
    queryKey: ['members', 'list', filters],
    queryFn: ({ signal }) => fetchMembers(filters, signal),
    // Mientras llega la búsqueda nueva se ve la lista anterior, sin parpadeos.
    placeholderData: keepPreviousData,
  })

  return (
    <>
      <div className="flex items-center justify-between gap-4">
        <h1 className="text-2xl font-bold">Socios</h1>
        <Link
          to="/socios/nuevo"
          className="flex min-h-11 items-center rounded-xl bg-brand-orange px-4 font-bold text-brand-black"
        >
          + Nuevo socio
        </Link>
      </div>

      <input
        type="search"
        aria-label="Buscar socio"
        placeholder="Nombre, apellido o DNI"
        value={search}
        onChange={(event) => setSearch(event.target.value)}
        className="mt-4 min-h-12 w-full rounded-xl bg-white px-4 text-base text-neutral-900 outline-none focus:ring-2 focus:ring-brand-orange"
      />

      <div role="group" aria-label="Filtrar por estado" className="-mx-4 mt-3 flex gap-2 overflow-x-auto px-4 pb-2">
        {FILTERS.map(({ key, label }) => (
          <button
            key={key}
            type="button"
            aria-pressed={key === filter.key}
            onClick={() => setFilterKey(key)}
            className={`min-h-11 shrink-0 rounded-full px-4 font-medium ${key === filter.key ? 'bg-brand-orange text-brand-black' : 'bg-brand-surface text-neutral-300'}`}
          >
            {label}
          </button>
        ))}
      </div>

      <div className="mt-3">
        {membersQuery.isPending && <p className="text-neutral-400">Cargando socios…</p>}
        {membersQuery.isError && (
          <ErrorMessage error={membersQuery.error} onRetry={() => void membersQuery.refetch()} />
        )}
        {membersQuery.isSuccess && (
          <MemberList
            members={membersQuery.data}
            isFiltered={Boolean(filters.search || filter.key)}
          />
        )}
      </div>
    </>
  )
}

function MemberList({ members, isFiltered }: { members: MemberSummary[]; isFiltered: boolean }) {
  if (members.length === 0) {
    return (
      <p role="status" className="text-neutral-400">
        {isFiltered ? 'No hay socios que coincidan.' : 'Todavía no hay socios registrados.'}
      </p>
    )
  }

  return (
    <>
      <p role="status" className="mb-2 text-sm text-neutral-400">
        {members.length === 1 ? '1 socio' : `${members.length} socios`}
      </p>
      <ul className="space-y-3">
        {members.map((member) => (
          <li key={member.id}>
            <Link
              to={`/socios/${member.id}`}
              className="flex items-center gap-4 rounded-2xl bg-white p-3 text-neutral-900 active:bg-neutral-200"
            >
              <MemberAvatar firstName={member.firstName} lastName={member.lastName} />
              <span className="min-w-0 flex-1 space-y-1">
                <span className="block text-lg leading-tight font-bold break-words">
                  {member.lastName}, {member.firstName}
                </span>
                <span className="block text-sm text-neutral-600">{dueDateText(member.billing)}</span>
                <MemberBadges billing={member.billing} incomplete={member.incomplete} />
              </span>
            </Link>
          </li>
        ))}
      </ul>
    </>
  )
}
