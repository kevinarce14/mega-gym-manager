import { isDemo } from './demo'
import { todayIso } from './format'

/** Hasta este día del mes, la demo abre los reportes en el mes anterior. */
const DEMO_PREVIOUS_MONTH_UNTIL = 10

/** El mes actual en Argentina, como "AAAA-MM". */
export function currentMonth() {
  return todayIso().slice(0, 7)
}

/**
 * Mes con el que se abren los reportes: el actual. En la demo, los primeros días, el anterior: el actual
 * casi no tiene pagos, y quien la visita vería una caja vacía. Con el selector se puede ir al actual.
 */
export function initialReportMonth(today = todayIso()) {
  const month = today.slice(0, 7)
  return isDemo() && Number(today.slice(8)) <= DEMO_PREVIOUS_MONTH_UNTIL ? addMonths(month, -1) : month
}

export function isMonth(text: string | null): text is string {
  return text !== null && /^\d{4}-(0[1-9]|1[0-2])$/.test(text)
}

/** addMonths("2026-12", 1) -> "2027-01" */
export function addMonths(month: string, count: number) {
  const [year, monthNumber] = month.split('-').map(Number)
  const total = year * 12 + (monthNumber - 1) + count
  return `${Math.floor(total / 12)}-${String((total % 12) + 1).padStart(2, '0')}`
}

/** "2026-12" -> "diciembre de 2026" */
export function formatMonth(month: string) {
  const [year, monthNumber] = month.split('-').map(Number)
  // Día 15 en UTC y mostrado en UTC: ninguna zona horaria lo corre a otro mes.
  return new Date(Date.UTC(year, monthNumber - 1, 15)).toLocaleDateString('es-AR', {
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  })
}
