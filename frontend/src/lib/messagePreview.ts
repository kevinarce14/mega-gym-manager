import { formatDate, todayIso } from './format'

/** Mismo control que el backend: las llaves solo pueden rodear una variable conocida. */
export function hasOnlyKnownVariables(message: string) {
  return !/[{}]/.test(message.replace(/\{(nombre|fecha|gimnasio|saldo)\}/g, ''))
}

/** Cómo le llegaría el mensaje a un socio de ejemplo. El texto real lo arma el backend. */
export function previewMessage(message: string, gymName: string) {
  const values: Record<string, string> = {
    nombre: 'Ana',
    fecha: formatDate(todayIso()),
    gimnasio: gymName.trim(),
    saldo: '$15.000',
  }
  // "\$?" delante de {saldo}: el monto ya trae el signo.
  return message.replace(/\$?\{(saldo)\}|\{(nombre|fecha|gimnasio)\}/g, (_, saldo, other) => values[saldo ?? other])
}
