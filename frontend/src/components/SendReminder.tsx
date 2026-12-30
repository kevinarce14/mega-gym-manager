import { useMutation, useQueryClient } from '@tanstack/react-query'
import { registerReminder, undoReminder, type Reminder, type ReminderType } from '../api/reminders'
import { formatDate } from '../lib/format'

type SendReminderProps = {
  reminder: Reminder
  label: string
}

const SENT_TEXT: Record<ReminderType, string> = {
  BEFORE: 'Recordatorio anticipado ya enviado',
  DUE: 'Recordatorio del día del vencimiento ya enviado',
  OVERDUE: 'Recordatorio de cuota vencida ya enviado',
  BALANCE: 'Recordatorio enviado hoy',
}

/**
 * Abre WhatsApp con el mensaje listo y registra el envío. Los de vencimiento se mandan una sola vez por
 * cuota: después queda la marca, con "No lo envié" por si abrió WhatsApp y no llegó a mandarlo.
 *
 * Es un enlace y no un botón con window.open: los navegadores del celular bloquean las ventanas que
 * se abren después de esperar una respuesta del servidor.
 */
export function SendReminder({ reminder, label }: SendReminderProps) {
  const { member, type, link } = reminder
  const queryClient = useQueryClient()
  const refresh = () => queryClient.invalidateQueries({ queryKey: ['members'] })

  const register = useMutation({
    mutationFn: () => registerReminder(member.id, type),
    // También si falla: puede ser porque la situación del socio cambió y la pantalla quedó vieja.
    onSettled: () => void refresh(),
  })
  const undo = useMutation({
    mutationFn: () => undoReminder(member.id, type),
    onSuccess: async () => {
      await refresh() // primero los datos nuevos: si no, la marca volvería a aparecer un instante
      register.reset()
    },
  })

  const sentOn = reminder.sentOn ?? register.data?.sentOn
  const canRepeat = type === 'BALANCE'
  const fullName = `${member.firstName} ${member.lastName}`

  return (
    <div>
      {sentOn && (
        <p role="status" className="mb-2 font-semibold text-green-800">
          ✓ {SENT_TEXT[type]}
          {!canRepeat && <span className="block text-sm font-normal text-neutral-600">{formatDate(sentOn)}</span>}
        </p>
      )}
      {(!sentOn || canRepeat) && (
        <a
          href={link}
          target="_blank"
          rel="noopener noreferrer"
          aria-label={`${sentOn ? 'Enviar de nuevo' : label} a ${fullName} por WhatsApp`}
          onClick={() => register.mutate()}
          className={`flex min-h-12 items-center justify-center rounded-xl border-2 border-brand-black px-4 text-center font-bold ${sentOn ? '' : 'bg-brand-black text-white'}`}
        >
          {sentOn ? 'Enviar de nuevo' : label}
        </a>
      )}
      {sentOn && !canRepeat && (
        <button
          type="button"
          aria-label={`No lo envié: volver a habilitar el recordatorio de ${fullName}`}
          disabled={undo.isPending}
          onClick={() => undo.mutate()}
          className="min-h-12 font-semibold underline disabled:opacity-60"
        >
          {undo.isPending ? 'Un momento…' : 'No lo envié'}
        </button>
      )}
      {register.isError && (
        <p role="alert" className="mt-2 rounded-xl bg-red-100 p-3 text-red-800">
          El envío no quedó registrado. {register.error.message}
        </p>
      )}
      {undo.isError && (
        <p role="alert" className="mt-2 rounded-xl bg-red-100 p-3 text-red-800">
          No se pudo deshacer. {undo.error.message}
        </p>
      )}
    </div>
  )
}
