import { act, cleanup, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { queryClient } from '../api/queryClient'
import { clearSession, getSessionState } from '../auth/session'
import { renderApp } from '../test/renderApp'

const fetchMock = vi.fn<typeof fetch>()
const google = { initialize: vi.fn(), renderButton: vi.fn() }
let accept: () => Response

beforeEach(() => {
  accept = () => Response.json({ id: 5, name: 'Juan Pérez', email: 'juan@example.com', pending: true })
  vi.stubEnv('VITE_GOOGLE_CLIENT_ID', 'test.apps.googleusercontent.com')
  vi.stubGlobal('fetch', fetchMock)
  vi.stubGlobal('google', { accounts: { id: google } })
  google.initialize.mockReset()
  google.renderButton.mockReset()
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (_url, init) =>
    init?.method === 'POST'
      ? accept()
      : Response.json({ employeeName: 'Juan Pérez', expiresAt: '2027-01-01T12:15:00Z' }),
  )
  clearSession()
  queryClient.clear()
})

afterEach(() => {
  cleanup()
  vi.unstubAllEnvs()
  vi.unstubAllGlobals()
})

async function chooseAccount() {
  await waitFor(() => expect(google.renderButton).toHaveBeenCalled())
  act(() => google.initialize.mock.lastCall![0].callback({ credential: 'id-token' }))
}

test('el empleado elige su cuenta y queda esperando la aprobación, sin sesión', async () => {
  renderApp('/empleado#codigo')
  expect(await screen.findByRole('heading', { name: 'Hola, Juan Pérez' })).toBeTruthy()
  await chooseAccount()

  expect(await screen.findByText('¡Listo! Falta que te aprueben')).toBeTruthy()
  expect(screen.getByText('juan@example.com')).toBeTruthy()
  expect(screen.getByRole('link', { name: 'Ir a iniciar sesión' }).getAttribute('href')).toBe('/login')
  const [url, init] = fetchMock.mock.lastCall!
  expect([url, init?.method, init?.body]).toEqual([
    '/api/public/invitations/codigo',
    'POST',
    '{"credential":"id-token"}',
  ])
  expect(getSessionState().session).toBeNull()
})

test('si la cuenta ya está registrada muestra el motivo y puede elegir otra', async () => {
  const detail = 'Esa cuenta de Google ya está registrada. Iniciá sesión o elegí otra.'
  accept = () => Response.json({ detail }, { status: 409 })
  renderApp('/empleado#codigo')
  await chooseAccount()
  expect((await screen.findByRole('alert')).textContent).toBe(detail)

  accept = () => Response.json({ id: 5, name: 'Juan Pérez', email: 'otra@example.com', pending: true })
  await chooseAccount()
  expect(await screen.findByText('otra@example.com')).toBeTruthy()
})

test('una invitación vencida, o la dirección sin código, muestran cómo seguir', async () => {
  fetchMock.mockImplementation(async () => Response.json({ detail: 'x' }, { status: 404 }))
  renderApp('/empleado#viejo')
  expect(await screen.findByText('Esta invitación ya no sirve')).toBeTruthy()
  cleanup()

  renderApp('/empleado')
  expect(screen.getByText('Esta invitación ya no sirve')).toBeTruthy()
})
