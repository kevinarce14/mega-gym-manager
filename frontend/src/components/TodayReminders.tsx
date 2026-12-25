import { Link } from 'react-router'
import type { Reminder } from '../api/reminders'
import { dueDateText } from '../lib/dueDateText'
import { MemberAvatar } from './MemberAvatar'
import { MemberBadges } from './MemberBadges'
import { SendReminder } from './SendReminder'

/** Lista "Recordatorios para hoy" del panel. Los ya enviados hoy quedan marcados, en su lugar. */
export function TodayReminders({ reminders }: { reminders: Reminder[] }) {
  const pending = reminders.filter((reminder) => !reminder.sentToday).length

  return (
    <section aria-labelledby="today-reminders" className="mt-8">
      <h2 id="today-reminders" className="text-xl font-bold">
        Recordatorios para hoy
      </h2>
      <p className="mt-1 mb-3 text-neutral-400">{summary(reminders.length, pending)}</p>
      <ul className="space-y-3">
        {reminders.map((reminder) => {
          const { member, type } = reminder
          return (
            <li key={`${member.id}-${type}`} className="rounded-2xl bg-white p-3 text-neutral-900">
              <Link to={`/socios/${member.id}`} className="mb-3 flex items-center gap-4">
                <MemberAvatar firstName={member.firstName} lastName={member.lastName} />
                <span className="min-w-0 flex-1 space-y-1">
                  <span className="block text-lg leading-tight font-bold break-words">
                    {member.lastName}, {member.firstName}
                  </span>
                  <span className="block text-sm text-neutral-600">
                    {type === 'DUE' ? 'Vence hoy' : dueDateText(member.billing)}
                  </span>
                  <MemberBadges billing={member.billing} incomplete={false} />
                </span>
              </Link>
              <SendReminder reminder={reminder} label="Enviar recordatorio" />
            </li>
          )
        })}
      </ul>
    </section>
  )
}

function summary(total: number, pending: number) {
  if (total === 0) return 'No hay avisos para mandar hoy.'
  if (pending === 0) return 'Ya enviaste todos los de hoy.'
  return pending === 1 ? 'Falta enviar 1.' : `Faltan enviar ${pending}.`
}
