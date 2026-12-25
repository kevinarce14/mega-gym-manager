import { apiRequest } from './client'
import type { MemberSummary } from './members'

export type ReminderType = 'BEFORE' | 'DUE' | 'OVERDUE' | 'BALANCE'

/** Un recordatorio listo para enviar. */
export type Reminder = {
  member: MemberSummary
  type: ReminderType
  typeLabel: string
  message: string
  /** Abre WhatsApp con el mensaje escrito. */
  link: string
  sentToday: boolean
}

/** Los que se le pueden mandar a un socio ahora: vencimiento y, si debe, saldo. */
export function fetchMemberReminders(memberId: number, signal?: AbortSignal) {
  return apiRequest<Reminder[]>(`/api/members/${memberId}/reminders`, { signal })
}

/** Deja registrado que se envió. */
export function registerReminder(memberId: number, type: ReminderType) {
  return apiRequest<Reminder>('/api/reminders', {
    method: 'POST',
    body: { memberId, type },
    // Al abrirse WhatsApp el celular puede pausar esta página: keepalive hace que el pedido llegue igual.
    keepalive: true,
  })
}
