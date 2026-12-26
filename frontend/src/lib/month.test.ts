import { expect, test } from 'vitest'
import { addMonths, formatMonth, isMonth } from './month'

test.each([
  ['2026-12', 1, '2027-01'],
  ['2027-01', -1, '2026-12'],
  ['2026-05', 1, '2026-06'],
  ['2026-11', 1, '2026-12'],
])('%s más %i meses es %s', (month, count, expected) => {
  expect(addMonths(month, count)).toBe(expected)
})

test('el mes se muestra en español', () => {
  expect(formatMonth('2026-12')).toBe('diciembre de 2026')
  expect(formatMonth('2027-01')).toBe('enero de 2027')
})

test('reconoce un mes válido', () => {
  expect(isMonth('2026-12')).toBe(true)
  expect(isMonth('2026-13')).toBe(false)
  expect(isMonth(null)).toBe(false)
})
