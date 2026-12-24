import { QueryClientProvider } from '@tanstack/react-query'
import { cleanup, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { apiRequest, ApiError } from './api/client'
import { queryClient } from './api/queryClient'
import App from './App'
import { clearSession, getSessionState, saveSession } from './auth/session'

const fetchMock = vi.fn<typeof fetch>()

const session = {
  accessToken: 'token-1',
  expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
  username: 'admin',
}

function renderApp(path = '/') {
  render(
    <QueryClientProvider client={queryClient}>
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

async function submitLogin() {
  const user = userEvent.setup()
  await user.type(screen.getByLabelText('Usuario'), 'admin')
  await user.type(screen.getByLabelText('Contraseña'), 'clave-segura')
  await user.click(screen.getByRole('button', { name: 'Ingresar' }))
}

beforeEach(() => {
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  clearSession()
})

afterEach(cleanup)

test('sin sesión manda al login y, al ingresar, vuelve a la pantalla pedida', async () => {
  fetchMock.mockResolvedValue(Response.json(session))
  renderApp('/socios')

  await submitLogin()

  expect(await screen.findByRole('heading', { name: 'Socios' })).toBeTruthy()
  expect(JSON.parse(fetchMock.mock.calls[0][1]?.body as string)).toEqual({
    username: 'admin',
    password: 'clave-segura',
  })
  expect(localStorage.getItem('megagym.session')).toContain('token-1')
})

test('con la contraseña incorrecta muestra el mensaje del backend y no dice que la sesión venció', async () => {
  fetchMock.mockResolvedValue(
    Response.json({ detail: 'Usuario o contraseña incorrectos.' }, { status: 401 }),
  )
  renderApp()

  await submitLogin()

  expect((await screen.findByRole('alert')).textContent).toBe('Usuario o contraseña incorrectos.')
  expect(getSessionState().expired).toBe(false)
})

test('con los campos vacíos avisa sin llamar al backend', async () => {
  renderApp()

  await userEvent.click(screen.getByRole('button', { name: 'Ingresar' }))

  expect(await screen.findByText('El usuario es obligatorio')).toBeTruthy()
  expect(screen.getByText('La contraseña es obligatoria')).toBeTruthy()
  expect(fetchMock).not.toHaveBeenCalled()
})

test('cerrar sesión vuelve al login y borra el token', async () => {
  saveSession(session)
  renderApp()

  await userEvent.click(screen.getByRole('button', { name: 'Cerrar sesión' }))

  expect(screen.getByRole('button', { name: 'Ingresar' })).toBeTruthy()
  expect(localStorage.getItem('megagym.session')).toBeNull()
})

test('si el backend rechaza el token, vuelve al login y avisa que la sesión venció', async () => {
  saveSession(session)
  renderApp()
  fetchMock.mockResolvedValue(Response.json({ detail: 'Tu sesión venció.' }, { status: 401 }))

  await expect(apiRequest('/api/members')).rejects.toBeInstanceOf(ApiError)

  expect(new Headers(fetchMock.mock.calls[0][1]?.headers).get('Authorization')).toBe('Bearer token-1')
  expect((await screen.findByRole('status')).textContent).toContain('Tu sesión venció')
})

test('un 401 tardío de una sesión anterior no cierra la nueva', async () => {
  saveSession(session)
  fetchMock.mockImplementation(async () => {
    saveSession({ ...session, accessToken: 'token-2' })
    return Response.json({}, { status: 401 })
  })

  await expect(apiRequest('/api/members')).rejects.toBeInstanceOf(ApiError)

  expect(getSessionState().session?.accessToken).toBe('token-2')
})

test('con el backend apagado da un mensaje claro', async () => {
  fetchMock.mockResolvedValue(new Response('', { status: 502 }))
  await expect(apiRequest('/api/members')).rejects.toThrow('El servidor no responde')

  fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))
  await expect(apiRequest('/api/members')).rejects.toThrow('No se pudo conectar')
})
