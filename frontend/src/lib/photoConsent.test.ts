import { expect, test } from 'vitest'
import { isMinor } from './photoConsent'

test('es menor hasta el día que cumple 18', () => {
  expect(isMinor('2008-12-30', '2026-12-29')).toBe(true)
  expect(isMinor('2008-12-29', '2026-12-29')).toBe(false)
  expect(isMinor(null, '2026-12-29')).toBe(false)
})
