import { Link } from 'react-router'
import type { MemberSummary } from '../api/members'
import { dueDateText } from '../lib/dueDateText'
import { MemberAvatar } from './MemberAvatar'
import { MemberBadges } from './MemberBadges'

type MemberListProps = {
  members: MemberSummary[]
  /** A dónde lleva tocar un socio: su ficha, registrar un pago, etc. */
  linkTo: (member: MemberSummary) => string
  isFiltered: boolean
}

export function MemberList({ members, linkTo, isFiltered }: MemberListProps) {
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
              to={linkTo(member)}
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
