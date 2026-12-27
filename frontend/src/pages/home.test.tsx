import { cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const dashboard = {
  members: { upToDate: 120, dueSoon: 8, overdue: 15, inactive: 30, withDebt: 4, incomplete: 11 },
  reminders: [],
}

const fetchMock = vi.fn<typeof fetch>()

beforeEach(() => {
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (url) =>
    Response.json(String(url).endsWith('/api/dashboard') ? dashboard : []),
  )
  clearSession()
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

test('el saludo muestra el usuario con mayúscula inicial', async () => {
  renderApp('/')
  expect(await screen.findByRole('heading', { name: '¡Hola, Admin!' })).toBeTruthy()
})

test('el panel muestra cuántos socios hay en cada situación', async () => {
  renderApp('/')

  expect(await screen.findByRole('link', { name: '120 Al día' })).toBeTruthy()
  for (const name of ['8 Por vencer', '15 Vencidos', '4 Con deuda', 'Inactivos 30', 'Registro incompleto 11']) {
    expect(screen.getByRole('link', { name })).toBeTruthy()
  }
})

test.each([
  ['120 Al día', 'status=UP_TO_DATE'],
  ['8 Por vencer', 'status=DUE_SOON'],
  ['15 Vencidos', 'status=OVERDUE'],
  ['4 Con deuda', 'withDebt=true'],
  ['Inactivos 30', 'status=INACTIVE'],
  ['Registro incompleto 11', 'incomplete=true'],
])('tocar "%s" abre la lista filtrada', async (name, query) => {
  renderApp('/')

  await userEvent.click(await screen.findByRole('link', { name }))

  await waitFor(() =>
    expect(fetchMock.mock.calls.some(([url]) => String(url).endsWith(`/api/members?${query}`))).toBe(true),
  )
})

test('si falla la carga avisa, pero igual se puede registrar un pago', async () => {
  fetchMock.mockImplementation(async () => Response.json({ detail: 'Algo falló.' }, { status: 400 }))
  renderApp('/')

  expect((await screen.findByRole('alert')).textContent).toContain('Algo falló.')
  expect(screen.getByRole('link', { name: 'Registrar pago' })).toBeTruthy()
})
