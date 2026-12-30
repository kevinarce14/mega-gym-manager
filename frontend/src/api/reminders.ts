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
  /**
   * Día en que se envió ("2027-03-12"); null si todavía no. Los de vencimiento se mandan una vez por
   * cuota. El de saldo se puede repetir, y solo trae fecha si se envió hoy.
   */
  sentOn: string | null
}

/** Los de un socio en este momento: vencimiento y, si debe, saldo. Incluye los ya enviados. */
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

/** "No lo envié": borra el registro y se puede mandar otra vez. */
export function undoReminder(memberId: number, type: ReminderType) {
  return apiRequest<void>(`/api/members/${memberId}/reminders/${type}`, { method: 'DELETE' })
}
