import { expect, test } from 'vitest'
import { formatDate, todayIso } from './format'
import { hasOnlyKnownVariables, previewMessage } from './messagePreview'

test('completa las variables con un socio de ejemplo', () => {
  expect(previewMessage('Hola {nombre}: {fecha} en {gimnasio}', ' MEGA GYM ')).toBe(
    `Hola Ana: ${formatDate(todayIso())} en MEGA GYM`,
  )
  expect(previewMessage('Debés {saldo}', '')).toBe('Debés $15.000')
  expect(previewMessage('Debés ${saldo}', '')).toBe('Debés $15.000')
})

test.each([
  ['Hola {nombre}, debés {saldo}', true],
  ['Sin variables', true],
  ['Hola {nombr}', false],
  ['Hola {nombre', false],
  ['Hola nombre}', false],
  ['Hola {{nombre}}', false],
])('"%s" es válido: %s', (message, expected) => {
  expect(hasOnlyKnownVariables(message)).toBe(expected)
})
