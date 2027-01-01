import { cleanup, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession, type Session } from '../auth/session'
import { renderApp } from '../test/renderApp'

const ana = {
  id: 7,
  firstName: 'Ana',
  lastName: 'Gómez',
  phone: '5491130601712',
  dni: '30111222',
  incomplete: false,
  billing: { status: 'OVERDUE', statusLabel: 'Vencido', dueDate: '2026-12-24', balance: 10000 },
  joinedAt: '2026-11-01',
  registeredBy: 'juan',
}
const fee = {
  id: 1,
  periodStart: '2026-11-24',
  periodEnd: '2026-12-24',
  amountDue: 55000,
  paidAmount: 45000,
  balance: 10000,
  status: 'PARTIAL',
  payments: [
    { id: 11, paidAt: '2026-11-24', amount: 45000, paymentMethodLabel: 'Efectivo', voided: false, voidReason: null, registeredBy: 'juan' },
  ],
}
const reminder = { member: ana, type: 'OVERDUE', message: '¡Hola Ana!', sentOn: null }
const dashboard = {
  members: { upToDate: 120, dueSoon: 8, overdue: 15, inactive: 30, withDebt: 4, incomplete: 11 },
  reminders: [],
}

const fetchMock = vi.fn<typeof fetch>()
const requests = () => fetchMock.mock.calls.map(([url]) => String(url))

function logInAs(role?: Session['role']) {
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'juan@example.com',
    name: 'Juan Pérez',
    role,
  })
}

beforeEach(() => {
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (input) => {
    const url = String(input)
    if (url.endsWith('/api/dashboard')) return Response.json(dashboard)
    if (url.endsWith('/reminders')) return Response.json([reminder])
    if (url.endsWith('/fees')) return Response.json([fee])
    return Response.json(url.endsWith('/members/7') ? ana : [])
  })
  clearSession()
})

afterEach(cleanup)

const navigation = () =>
  within(screen.getByRole('navigation', { name: 'Principal' })).getAllByRole('link').map((link) => link.textContent)

test('el empleado ve el panel y los cobros, sin recordatorios, Reportes ni Configuración', async () => {
  logInAs('EMPLOYEE')
  renderApp('/')

  expect(await screen.findByRole('link', { name: '120 Al día' })).toBeTruthy()
  for (const name of ['Registrar pago', 'Día suelto', 'Bebida']) {
    expect(screen.getByRole('link', { name })).toBeTruthy()
  }
  expect(screen.queryByText('Recordatorios para hoy')).toBeNull()
  expect(navigation()).toEqual(['Inicio', 'Socios'])
})

test('en la ficha puede cobrar y editar, pero no anular, recordar ni dar de baja', async () => {
  logInAs('EMPLOYEE')
  renderApp('/socios/7')

  expect(await screen.findByText('Cobró: juan')).toBeTruthy()
  for (const name of ['Registrar pago', 'Cobrar saldo', 'Editar datos', 'Foto y permiso']) {
    expect(screen.getByRole('link', { name })).toBeTruthy()
  }
  expect(screen.queryByRole('button', { name: /^Anular/ })).toBeNull()
  expect(screen.queryByRole('button', { name: 'Dar de baja' })).toBeNull()
  // Ni siquiera los pide: el backend respondería 403 y se vería un error.
  expect(requests().some((url) => url.endsWith('/reminders'))).toBe(false)
})

test.each(['/reportes', '/configuracion', '/configuracion?ver=clave'])(
  'si escribe %s a mano, va al inicio',
  async (path) => {
    logInAs('EMPLOYEE')
    renderApp(path)

    expect(await screen.findByRole('heading', { name: '¡Hola, Juan Pérez!' })).toBeTruthy()
    expect(requests().every((url) => url.endsWith('/api/dashboard'))).toBe(true)
  },
)

test.each([['ADMIN' as const], [undefined]])('el dueño ve todo (rol guardado: %s)', async (role) => {
  logInAs(role)
  renderApp('/socios/7')

  expect(await screen.findByRole('button', { name: /^Anular el pago/ })).toBeTruthy()
  expect(await screen.findByText('Recordatorios por WhatsApp')).toBeTruthy()
  expect(screen.getByRole('button', { name: 'Dar de baja' })).toBeTruthy()
  expect(navigation()).toEqual(['Inicio', 'Socios', 'Reportes', 'Configuración'])
})
