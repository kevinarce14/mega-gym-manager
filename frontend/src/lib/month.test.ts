import { afterEach, expect, test, vi } from 'vitest'
import { addMonths, formatMonth, initialReportMonth, isMonth } from './month'

afterEach(() => {
  vi.unstubAllEnvs()
})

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

test('los reportes se abren en el mes actual, aunque recién empiece', () => {
  expect(initialReportMonth('2027-01-01')).toBe('2027-01')
})

test.each([
  ['2027-01-01', '2026-12'],
  ['2028-03-10', '2028-02'],
  ['2028-03-11', '2028-03'],
])('en la demo, el %s se abren en %s', (today, expected) => {
  vi.stubEnv('VITE_DEMO', 'true')
  expect(initialReportMonth(today)).toBe(expected)
})
