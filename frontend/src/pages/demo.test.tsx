import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const fetchMock = vi.fn<typeof fetch>()

beforeEach(() => {
  vi.stubEnv('VITE_DEMO', 'true')
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (url) =>
    Response.json(
      String(url).endsWith('/api/auth/login')
        ? { accessToken: 'token', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), username: 'demo' }
        : [],
    ),
  )
  clearSession()
})

afterEach(() => {
  cleanup()
  vi.unstubAllEnvs()
})

test('se entra con un botón, avisa que es una demo y no ofrece cambiar la contraseña', async () => {
  renderApp('/configuracion')
  expect(screen.queryByLabelText('Usuario')).toBeNull()

  await userEvent.click(screen.getByRole('button', { name: 'Entrar a la demo' }))

  expect(await screen.findByText('Demo con datos inventados.')).toBeTruthy()
  expect(JSON.parse(fetchMock.mock.calls[0][1]?.body as string).username).toBe('demo')
  expect(screen.getByRole('button', { name: 'Mensajes' })).toBeTruthy()
  expect(screen.queryByRole('button', { name: 'Contraseña' })).toBeNull()
})

test('no se pueden cargar fotos', async () => {
  const login = fetchMock.getMockImplementation()!
  const member = {
    id: 7,
    firstName: 'Ana',
    lastName: 'Gómez',
    hasPhoto: false,
    photoConsent: { accepted: true, decidedOn: '2026-12-01', method: 'DIGITAL', createdAt: '2026-12-01T12:00:00Z' },
  }
  fetchMock.mockImplementation(async (url, init) =>
    String(url).endsWith('/members/7') ? Response.json(member) : login(url, init),
  )
  renderApp('/socios/7/foto')
  await userEvent.click(screen.getByRole('button', { name: 'Entrar a la demo' }))

  expect(await screen.findByText('En la demo no se pueden cargar fotos.')).toBeTruthy()
  expect(screen.queryByText('Sacar foto')).toBeNull()
})
