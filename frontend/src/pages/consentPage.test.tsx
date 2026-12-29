import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { queryClient } from '../api/queryClient'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const page = {
  firstName: 'Ana',
  minor: false,
  gymName: 'MEGA GYM',
  noticeVersion: 1,
  notice: 'Queremos tener una foto tuya.\n\nEs opcional.\n\nLA AGENCIA atiende reclamos.',
}
const fetchMock = vi.fn<typeof fetch>()
let answer: () => Response

const posted = () => fetchMock.mock.calls.filter(([, init]) => init?.method === 'POST')

beforeEach(() => {
  answer = () => new Response(null, { status: 204 })
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (_url, init) => (init?.method === 'POST' ? answer() : Response.json(page)))
  clearSession()
  queryClient.clear()
})

afterEach(cleanup)

test('el socio lee el aviso y acepta con su DNI, sin login', async () => {
  // Aunque en ese teléfono haya una sesión, no se manda su token.
  saveSession({ accessToken: 'token', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), username: 'admin' })
  renderApp('/permiso#codigo')
  expect(await screen.findByText('Es opcional.')).toBeTruthy()
  expect(screen.getByText('LA AGENCIA atiende reclamos.')).toBeTruthy()
  const checkbox = screen.getByRole<HTMLInputElement>('checkbox')
  expect(checkbox.checked).toBe(false)

  await userEvent.type(screen.getByLabelText('Tu DNI'), '30111222')
  await userEvent.click(screen.getByRole('button', { name: 'Acepto' }))
  expect(posted()).toEqual([]) // falta tildar que leyó el aviso

  await userEvent.click(checkbox)
  await userEvent.click(screen.getByRole('button', { name: 'Acepto' }))

  expect(await screen.findByText('¡Listo, gracias!')).toBeTruthy()
  const [[url, init]] = posted()
  expect(url).toBe('/api/public/consents/codigo')
  expect(JSON.parse(init?.body as string)).toEqual({ accepted: true, noticeVersion: 1, dni: '30111222' })
  expect(new Headers(init?.headers).has('Authorization')).toBe(false)
})

test('puede decir que no sin completar nada', async () => {
  renderApp('/permiso#codigo')
  await userEvent.click(await screen.findByRole('button', { name: 'Prefiero que no' }))
  await userEvent.click(screen.getByRole('button', { name: 'Volver' })) // lo tocó sin querer
  expect(posted()).toEqual([])

  await userEvent.click(screen.getByRole('button', { name: 'Prefiero que no' }))
  await userEvent.click(screen.getByRole('button', { name: 'Sí, sin foto' }))

  expect(await screen.findByText(/No vamos a guardar ninguna foto/)).toBeTruthy()
  expect(JSON.parse(posted()[0][1]?.body as string)).toEqual({ accepted: false, noticeVersion: 1 })
})

test('por un menor pide los datos del adulto', async () => {
  fetchMock.mockImplementation(async (_url, init) =>
    init?.method === 'POST' ? answer() : Response.json({ ...page, minor: true }),
  )
  renderApp('/permiso#codigo')
  await userEvent.type(await screen.findByLabelText('Tu nombre y apellido'), 'Rosa Gómez')
  await userEvent.type(screen.getByLabelText('Tu DNI (el del adulto)'), '20111222')
  await userEvent.click(screen.getByRole('checkbox', { name: /Soy la madre, el padre o el tutor de Ana/ }))
  await userEvent.click(screen.getByRole('button', { name: 'Acepto' }))

  await screen.findByText('¡Listo, gracias!')
  expect(JSON.parse(posted()[0][1]?.body as string)).toMatchObject({ guardianName: 'Rosa Gómez', dni: '20111222' })
})

test('si el DNI no coincide muestra el aviso y permite corregirlo', async () => {
  answer = () => Response.json({ detail: 'Ese DNI no coincide con el que se registró.' }, { status: 400 })
  renderApp('/permiso#codigo')
  await userEvent.type(await screen.findByLabelText('Tu DNI'), '11222333')
  await userEvent.click(screen.getByRole('checkbox'))
  await userEvent.click(screen.getByRole('button', { name: 'Acepto' }))

  expect((await screen.findByRole('alert')).textContent).toContain('no coincide')
  expect(screen.getByLabelText<HTMLInputElement>('Tu DNI').value).toBe('11222333')
})

test('un código vencido, o la dirección sin código, muestran cómo seguir', async () => {
  fetchMock.mockImplementation(async () => Response.json({ detail: 'x' }, { status: 404 }))
  renderApp('/permiso#viejo')
  expect(await screen.findByText('Este código ya no sirve')).toBeTruthy()
  cleanup()

  renderApp('/permiso')
  expect(screen.getByText('Este código ya no sirve')).toBeTruthy()
})
