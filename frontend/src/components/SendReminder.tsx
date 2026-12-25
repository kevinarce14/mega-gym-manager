import { useMutation, useQueryClient } from '@tanstack/react-query'
import { registerReminder, type Reminder } from '../api/reminders'

type SendReminderProps = {
  reminder: Reminder
  label: string
}

/**
 * Abre WhatsApp con el mensaje listo y registra el envío.
 *
 * Es un enlace y no un botón con window.open: los navegadores del celular bloquean las ventanas que
 * se abren después de esperar una respuesta del servidor.
 */
export function SendReminder({ reminder, label }: SendReminderProps) {
  const { member, type, link, sentToday } = reminder
  const queryClient = useQueryClient()
  const mutation = useMutation({
    mutationFn: () => registerReminder(member.id, type),
    // También si falla: puede ser porque la situación del socio cambió y la pantalla quedó vieja.
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['members'] }),
  })
  const isSent = sentToday || mutation.isSuccess

  return (
    <div>
      {isSent && (
        <p role="status" className="mb-2 font-semibold text-green-800">
          ✓ Recordatorio enviado hoy
        </p>
      )}
      <a
        href={link}
        target="_blank"
        rel="noopener noreferrer"
        aria-label={`${isSent ? 'Enviar de nuevo' : label} a ${member.firstName} ${member.lastName} por WhatsApp`}
        onClick={() => mutation.mutate()}
        className={`flex min-h-12 items-center justify-center rounded-xl border-2 border-brand-black px-4 text-center font-bold ${isSent ? '' : 'bg-brand-black text-white'}`}
      >
        {isSent ? 'Enviar de nuevo' : label}
      </a>
      {mutation.isError && (
        <p role="alert" className="mt-2 rounded-xl bg-red-100 p-3 text-red-800">
          El envío no quedó registrado. {mutation.error.message}
        </p>
      )}
    </div>
  )
}
