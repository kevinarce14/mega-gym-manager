import { capitalize } from './format'

export type MemberDraft = { firstName?: string; lastName?: string; dni?: string }

/**
 * Convierte lo que se buscó en los primeros datos del socio nuevo, para no escribirlos dos veces:
 * "juan carlos pérez" -> nombre "Juan Carlos", apellido "Pérez"; "30.111.222" -> DNI.
 * Es una suposición (podría tener dos apellidos): el formulario permite corregirla.
 */
export function draftFromSearch(search: string): MemberDraft {
  const text = search.trim()
  if (/^[\d.\s-]+$/.test(text)) return { dni: text }
  const words = text.split(/\s+/).filter(Boolean).map(capitalize)
  if (words.length < 2) return { firstName: words[0] }
  return { firstName: words.slice(0, -1).join(' '), lastName: words.at(-1) }
}
