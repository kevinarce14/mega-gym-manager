import { expect, test } from 'vitest'
import { formatAmount, formatDate, formatMoney, formatPhone, parseMoney } from './format'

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

test.each([
  ['55000', 55000],
  ['55.000', 55000],
  ['$ 1.250.000,50', 1250000.5],
  ['5.50', null], // ¿5,50 o 550? No se adivina
  ['55.00', null],
  ['-100', null],
  ['', null],
])('lee el monto "%s"', (text, expected) => {
  expect(parseMoney(text)).toBe(expected)
})

test('el monto sugerido se puede volver a leer', () => {
  expect(formatAmount(5500)).toBe('5.500')
  expect(parseMoney(formatAmount(165000))).toBe(165000)
})
