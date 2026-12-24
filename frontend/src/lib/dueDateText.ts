import type { MemberBilling } from '../api/members'
import { formatDate } from './format'

export function dueDateText({ status, dueDate }: MemberBilling) {
  if (!dueDate) return 'Sin pagos registrados'
  const isPast = status === 'OVERDUE' || status === 'INACTIVE'
  return `${isPast ? 'Venció' : 'Vence'} el ${formatDate(dueDate)}`
}
