import type { Member } from '../api/members'
import { formatDate, todayIso } from './format'

const ADULT_AGE = 18

/** Menor de 18 según su fecha de nacimiento. Es opcional: si falta, no se puede saber. */
export function isMinor(birthDate: string | null, today = todayIso()) {
  if (!birthDate) return false
  const adultSince = `${Number(today.slice(0, 4)) - ADULT_AGE}${today.slice(4)}`
  return birthDate > adultSince // las fechas AAAA-MM-DD se pueden comparar como texto
}

/** "Aceptó el 29/12/2026 desde su teléfono". */
export function consentText({ photoConsent: consent }: Pick<Member, 'photoConsent'>) {
  if (!consent) return 'Falta preguntarle'
  if (!consent.accepted) return `No quiere foto (${formatDate(consent.decidedOn)})`
  const date = formatDate(consent.decidedOn)
  if (consent.guardianName) {
    const how = consent.method === 'PAPER' ? 'Firmó' : 'Aceptó'
    return `${how} ${consent.guardianName} (DNI ${consent.guardianDni}) el ${date}`
  }
  return consent.method === 'PAPER' ? `Firmó la hoja el ${date}` : `Aceptó el ${date} desde su teléfono`
}
