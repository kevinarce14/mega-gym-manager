import { expect, test } from 'vitest'
import { formatDate, formatMoney, formatPhone } from './format'

test('la fecha no se corre de día', () => {
  expect(formatDate('2027-03-01')).toBe('01/03/2027')
})

test('los montos llevan punto de miles y centavos solo si hacen falta', () => {
  // Intl separa el signo con un espacio especial (que no corta el renglón).
  expect(formatMoney(55000).replace(/\s/g, ' ')).toBe('$ 55.000')
  expect(formatMoney(1500.5).replace(/\s/g, ' ')).toBe('$ 1.500,50')
})

test('el teléfono se muestra en formato local', () => {
  expect(formatPhone('5491130601712')).toBe('11 3060-1712')
  expect(formatPhone('5492214567890')).toBe('2214567890')
})
