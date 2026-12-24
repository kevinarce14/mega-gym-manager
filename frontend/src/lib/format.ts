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
 * "5491130601712" -> "11 3060-1712".
 * Fuera del AMBA el código de área tiene 3 o 4 dígitos y no se puede saber dónde cortar: va todo junto.
 */
export function formatPhone(phone: string) {
  const local = phone.replace(/^549/, '')
  return local.replace(/^(11)(\d{4})(\d{4})$/, '$1 $2-$3')
}
