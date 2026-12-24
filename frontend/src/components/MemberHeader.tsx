import type { ReactNode } from 'react'
import type { Member } from '../api/members'
import { dueDateText } from '../lib/dueDateText'
import { MemberAvatar } from './MemberAvatar'

/** Foto y nombre grandes, para confirmar de un vistazo que es la persona correcta. */
export function MemberHeader({ member, children }: { member: Member; children?: ReactNode }) {
  return (
    <section className="rounded-2xl bg-white p-4 text-neutral-900">
      <div className="flex items-center gap-4">
        <MemberAvatar firstName={member.firstName} lastName={member.lastName} className="size-20 text-2xl" />
        <div className="min-w-0 flex-1">
          <p className="text-xl leading-tight font-bold break-words">
            {member.firstName} {member.lastName}
          </p>
          <p className="text-neutral-600">{dueDateText(member.billing)}</p>
        </div>
      </div>
      {children}
    </section>
  )
}
