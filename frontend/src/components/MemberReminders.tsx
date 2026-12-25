import { useQuery } from '@tanstack/react-query'
import { fetchMemberReminders } from '../api/reminders'
import { ErrorMessage } from './ErrorMessage'
import { SendReminder } from './SendReminder'

/** Recordatorios en la ficha del socio, con el texto que se va a mandar. */
export function MemberReminders({ memberId }: { memberId: number }) {
  const remindersQuery = useQuery({
    queryKey: ['members', 'reminders', memberId],
    queryFn: ({ signal }) => fetchMemberReminders(memberId, signal),
    staleTime: 0, // el mensaje y el teléfono tienen que ser los de ahora
  })

  if (remindersQuery.isPending) return null
  if (remindersQuery.isError) {
    return <ErrorMessage error={remindersQuery.error} onRetry={() => void remindersQuery.refetch()} />
  }
  if (remindersQuery.data.length === 0) return null // nunca pagó: no hay nada para recordar

  return (
    <section aria-labelledby="member-reminders" className="rounded-2xl bg-white p-5 text-neutral-900">
      <h2 id="member-reminders" className="mb-3 text-lg font-bold">
        Recordatorios por WhatsApp
      </h2>
      <ul className="space-y-5">
        {remindersQuery.data.map((reminder) => (
          <li key={reminder.type}>
            <p className="mb-3 rounded-xl bg-neutral-100 p-3 text-neutral-700">{reminder.message}</p>
            <SendReminder
              reminder={reminder}
              label={reminder.type === 'BALANCE' ? 'Recordar saldo' : 'Enviar recordatorio'}
            />
          </li>
        ))}
      </ul>
    </section>
  )
}
