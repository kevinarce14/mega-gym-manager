import { act, cleanup, fireEvent, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, getSessionState } from '../auth/session'
import { renderApp } from '../test/renderApp'

const fetchMock = vi.fn<typeof fetch>()
const google = { initialize: vi.fn(), renderButton: vi.fn() }

beforeEach(() => {
  vi.stubEnv('VITE_GOOGLE_CLIENT_ID', 'test.apps.googleusercontent.com')
  vi.stubGlobal('fetch', fetchMock)
  vi.stubGlobal('google', { accounts: { id: google } })
  fetchMock.mockReset()
  google.initialize.mockReset()
  google.renderButton.mockReset()
  clearSession()
})

afterEach(() => {
  cleanup()
  vi.unstubAllEnvs()
  vi.unstubAllGlobals()
})

const googleScript = () => document.querySelector('script[src*="accounts.google.com"]')

/** Simula que la persona eligió su cuenta en la ventana de Google. */
async function chooseAccount(credential: string) {
  await waitFor(() => expect(google.renderButton).toHaveBeenCalled())
  act(() => google.initialize.mock.lastCall![0].callback({ credential }))
}

test('entra con Google: manda la credencial al backend y abre la sesión', async () => {
  fetchMock.mockImplementation(async (url) =>
    Response.json(
      String(url).endsWith('/api/auth/google')
        ? { accessToken: 'token-g', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), username: 'admin' }
        : [],
    ),
  )
  renderApp('/socios')
  await chooseAccount('id-token')

  await waitFor(() => expect(getSessionState().session?.accessToken).toBe('token-g'))
  const [url, init] = fetchMock.mock.calls[0]
  expect([url, init?.method, init?.body]).toEqual(['/api/auth/google', 'POST', '{"credential":"id-token"}'])
  expect(google.initialize.mock.lastCall![0].client_id).toBe('test.apps.googleusercontent.com')
  expect(screen.queryByLabelText('Contraseña')).toBeNull()
})

test('con una cuenta no habilitada muestra el motivo y se queda en el login', async () => {
  const detail = 'Tu cuenta de Google no está habilitada en MEGA GYM.'
  fetchMock.mockImplementation(async () => Response.json({ detail }, { status: 403 }))
  renderApp('/login')
  await chooseAccount('de-otro')

  expect((await screen.findByRole('alert')).textContent).toBe(detail)
  expect(getSessionState().session).toBeNull()
})

test('si no se puede cargar Google, avisa y deja entrar con contraseña', async () => {
  vi.stubGlobal('google', undefined)
  renderApp('/login')
  fireEvent.error(googleScript()!)

  expect(await screen.findByText(/No se pudo cargar el inicio con Google/)).toBeTruthy()
  expect(screen.getByRole('button', { name: 'Ingresar' })).toBeTruthy()
  expect(googleScript()).toBeNull()
})

test.each([
  ['sin Client ID', 'VITE_GOOGLE_CLIENT_ID', ''],
  ['en la demo', 'VITE_DEMO', 'true'],
])('%s no ofrece Google ni carga su biblioteca', (_, name, value) => {
  vi.stubEnv(name, value)
  vi.stubGlobal('google', undefined)
  renderApp('/login')

  expect(screen.queryByText('o con tu usuario')).toBeNull()
  expect(googleScript()).toBeNull()
})
