import { cleanup, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import type { Employee } from '../api/employees'
import { queryClient } from '../api/queryClient'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const juan: Employee = { id: 5, name: 'Juan Pérez', email: 'juan@example.com', pending: false }
const eva: Employee = { id: 6, name: 'Eva Díaz', email: 'eva@example.com', pending: true }

const fetchMock = vi.fn<typeof fetch>()
let employees: Employee[]
let onWrite: (method: string, url: string) => Response

const writes = () =>
  fetchMock.mock.calls
    .filter(([, init]) => init?.method && init.method !== 'GET')
    .map(([url, init]) => [init!.method, String(url), init?.body ? JSON.parse(init.body as string) : null])

const click = async (name: string) => userEvent.click(await screen.findByRole('button', { name }))

beforeEach(() => {
  employees = [juan]
  onWrite = () => Response.json({ token: 'codigo', expiresAt: '2027-01-01T12:15:00Z' }, { status: 201 })
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (url, init) =>
    init?.method && init.method !== 'GET' ? onWrite(init.method, String(url)) : Response.json(employees),
  )
  clearSession()
  queryClient.clear()
  saveSession({ accessToken: 'token', expiresAt: new Date(Date.now() + 3_600_000).toISOString(), username: 'admin' })
})

afterEach(() => {
  cleanup()
  vi.unstubAllEnvs()
})

test('agregar: muestra el QR y, cuando el empleado lo usa, aparece para aprobarlo', async () => {
  renderApp('/configuracion')
  await click('Empleados')
  await click('Agregar empleado')
  await click('Mostrar el QR')
  expect(screen.getByText('Escribí el nombre del empleado')).toBeTruthy()
  await userEvent.type(screen.getByLabelText('Nombre y apellido del empleado'), 'Eva Díaz')
  await click('Mostrar el QR')

  expect(await screen.findByRole('img', { name: 'Código QR para Eva Díaz' })).toBeTruthy()
  expect(writes()).toEqual([['POST', '/api/employees/invitations', { name: 'Eva Díaz' }]])

  employees = [eva, juan] // lo escaneó
  const waiting = await screen.findByRole('region', { name: 'Esperan tu aprobación' }, { timeout: 5000 })
  expect(within(waiting).getByText('eva@example.com')).toBeTruthy()
  expect(screen.queryByRole('img', { name: /Código QR/ })).toBeNull()

  onWrite = () => {
    employees = [{ ...eva, pending: false }, juan]
    return Response.json(employees[0])
  }
  await click('Aprobar a Eva Díaz')
  expect(await screen.findByRole('button', { name: 'Quitar acceso a Eva Díaz' })).toBeTruthy()
  expect(screen.queryByText('Esperan tu aprobación')).toBeNull()
  expect(writes().at(-1)).toEqual(['POST', '/api/employees/6/approve', null])
}, 10_000)

test('se puede rechazar a alguien que no se reconoce', async () => {
  employees = [eva]
  onWrite = () => {
    employees = []
    return new Response(null, { status: 204 })
  }
  renderApp('/configuracion?ver=empleados')
  await click('Rechazar a Eva Díaz')

  await waitFor(() => expect(screen.queryByText('Eva Díaz')).toBeNull())
  expect(screen.getByText('Todavía no hay empleados con acceso.')).toBeTruthy()
  expect(writes()).toEqual([['DELETE', '/api/employees/6', null]])
})

test('quitar el acceso pide confirmar', async () => {
  onWrite = () => {
    employees = []
    return new Response(null, { status: 204 })
  }
  renderApp('/configuracion?ver=empleados')
  await click('Quitar acceso a Juan Pérez')
  await click('Cancelar')
  expect(writes()).toEqual([])

  await click('Quitar acceso a Juan Pérez')
  await click('Sí, quitar')
  await waitFor(() => expect(screen.queryByText('juan@example.com')).toBeNull())
  expect(writes()).toEqual([['DELETE', '/api/employees/5', null]])
})

test('si falla, muestra el motivo y el empleado sigue en la lista', async () => {
  employees = [eva]
  const detail = 'Ya no tiene acceso. Para que vuelva, invitalo de nuevo.'
  onWrite = () => Response.json({ detail }, { status: 400 })
  renderApp('/configuracion?ver=empleados')
  await click('Aprobar a Eva Díaz')

  expect((await screen.findByRole('alert')).textContent).toBe(detail)
  expect(screen.getByText('Eva Díaz')).toBeTruthy()
})

test('en la demo no se ofrece: todos comparten el usuario y no hay Google', async () => {
  vi.stubEnv('VITE_DEMO', 'true')
  renderApp('/configuracion?ver=empleados')

  expect(await screen.findByRole('button', { name: 'Precios' })).toBeTruthy()
  expect(screen.queryByRole('button', { name: 'Empleados' })).toBeNull()
  expect(fetchMock.mock.calls.some(([url]) => String(url).includes('/api/employees'))).toBe(false)
})
