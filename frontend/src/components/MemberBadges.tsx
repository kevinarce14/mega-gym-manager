import type { MemberBilling, MemberStatus } from '../api/members'

const STATUS_CLASSES: Record<MemberStatus, string> = {
  UP_TO_DATE: 'bg-status-active text-brand-black',
  DUE_SOON: 'bg-status-expiring text-brand-black',
  OVERDUE: 'bg-status-expired text-white',
  INACTIVE: 'bg-status-inactive text-white',
}

type MemberBadgesProps = {
  billing: MemberBilling
  incomplete: boolean
}

/** Estado del socio (con color y texto) y sus etiquetas extra. */
export function MemberBadges({ billing, incomplete }: MemberBadgesProps) {
  return (
    <span className="flex flex-wrap gap-2 text-sm font-semibold">
      <span className={`rounded-full px-3 py-0.5 ${STATUS_CLASSES[billing.status]}`}>
        {billing.statusLabel}
      </span>
      {billing.balance > 0 && (
        <span className="rounded-full border border-status-expired px-3 py-0.5 text-status-expired">
          Con deuda
        </span>
      )}
      {incomplete && (
        <span className="rounded-full border border-neutral-400 px-3 py-0.5 text-neutral-600">
          Incompleto
        </span>
      )}
    </span>
  )
}
