/** "2027-04-15" -> "15/04/2027". No usa Date: la tomaría como UTC y en Argentina daría el día anterior. */
export function formatDate(isoDate: string) {
  return isoDate.split('-').reverse().join('/')
}

const moneyFormat = new Intl.NumberFormat('es-AR', {
  style: 'currency',
  currency: 'ARS',
  trailingZeroDisplay: 'stripIfInteger',
})

/** 55000 -> "$ 55.000" */
export function formatMoney(amount: number) {
  return moneyFormat.format(amount)
}

/**
 * Lee un monto escrito a la argentina: "55000", "55.000" o "55.000,50".
 * Devuelve null si no se entiende: mejor avisar que adivinar cuánta plata es.
 */
export function parseMoney(text: string) {
  const value = text.replace(/[\s$]/g, '')
  if (!/^(\d+|\d{1,3}(\.\d{3})+)(,\d{1,2})?$/.test(value)) return null
  return Number(value.replaceAll('.', '').replace(',', '.'))
}

/** "cesar" -> "Cesar". El resto del texto queda igual. */
export function capitalize(text: string) {
  return text.charAt(0).toLocaleUpperCase('es-AR') + text.slice(1)
}

/** 55000 -> "55.000", para completar un campo que se puede editar. */
export function formatAmount(amount: number) {
  return amount.toLocaleString('es-AR', { maximumFractionDigits: 2, useGrouping: 'always' })
}

/**
 * "5491130601712" -> "11 3060-1712".
 * Fuera del AMBA el código de área tiene 3 o 4 dígitos y no se puede saber dónde cortar: va todo junto.
 */
export function formatPhone(phone: string) {
  const local = phone.replace(/^549/, '')
  return local.replace(/^(11)(\d{4})(\d{4})$/, '$1 $2-$3')
}

/** La fecha de hoy en Argentina como "AAAA-MM-DD", aunque el celular tenga otra zona horaria. */
export function todayIso() {
  // El formato de Suecia (sv-SE) es justo AAAA-MM-DD.
  return new Date().toLocaleDateString('sv-SE', { timeZone: 'America/Argentina/Buenos_Aires' })
}
