import { cleanup, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const fetchMock = vi.fn<typeof fetch>()
let onPrice: () => Response
let onCreate: (body: { paymentMethod: string; amount: number }) => Response

const created = () =>
  fetchMock.mock.calls
    .filter(([url, init]) => String(url) === '/api/day-passes' && init?.method === 'POST')
    .map(([, init]) => JSON.parse(init?.body as string))

const amountInput = () => screen.findByLabelText<HTMLInputElement>('Monto ($)')
const registerButton = () => screen.getByRole<HTMLButtonElement>('button', { name: 'Registrar' })

beforeEach(() => {
  onPrice = () => Response.json({ id: 1, amount: 10000, validFrom: '2026-12-01' })
  onCreate = ({ amount }) =>
    Response.json({ id: 5, paidAt: '2026-12-31', amount, paymentMethodLabel: 'Mercado Pago' }, { status: 201 })
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (url, init) => {
    if (init?.method === 'POST') return onCreate(JSON.parse(init.body as string))
    if (String(url).endsWith('/api/day-passes/price')) return onPrice()
    return Response.json({
      members: { upToDate: 0, dueSoon: 0, overdue: 0, inactive: 0, withDebt: 0, incomplete: 0 },
      reminders: [],
    })
  })
  clearSession()
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

test('desde el inicio se cobra un día sin pedir datos de la persona', async () => {
  renderApp('/')
  await userEvent.click(screen.getByRole('link', { name: 'Cobrar un día suelto' }))
  await screen.findByDisplayValue('10.000')
  expect(screen.getAllByRole('textbox')).toHaveLength(1) // solo el monto

  await userEvent.click(screen.getByLabelText('Mercado Pago'))
  await userEvent.click(registerButton())

  expect(await screen.findByRole('heading', { name: 'Día registrado' })).toBeTruthy()
  expect(screen.getByText(/10\.000/).parentElement?.textContent).toContain('Mercado Pago')
  expect(created()).toEqual([{ paymentMethod: 'MERCADO_PAGO', amount: 10000 }])

  await userEvent.click(screen.getByRole('button', { name: 'Cobrar otro día' }))
  expect((await amountInput()).value).toBe('10.000')
})

test('se puede cobrar otro monto, pero no uno inválido', async () => {
  renderApp('/pagos/dia')
  await screen.findByDisplayValue('10.000')

  await userEvent.clear(await amountInput())
  expect(screen.getByText('Ingresá un monto válido, por ejemplo 10.000')).toBeTruthy()
  expect(registerButton().disabled).toBe(true)
  await userEvent.type(await amountInput(), '8.000')
  await userEvent.click(registerButton())

  await screen.findByRole('heading', { name: 'Día registrado' })
  expect(created()).toEqual([{ paymentMethod: 'CASH', amount: 8000 }])
})

test('sin un precio cargado se escribe el monto a mano', async () => {
  onPrice = () => Response.json({ detail: 'No hay un precio por día cargado.' }, { status: 400 })
  renderApp('/pagos/dia')

  expect((await screen.findByRole('alert')).textContent).toContain('Podés escribir el monto a mano')
  expect(registerButton().disabled).toBe(true)
  await userEvent.type(await amountInput(), '10.000')
  await userEvent.click(registerButton())

  await screen.findByRole('heading', { name: 'Día registrado' })
})

test('si no se sabe si se guardó, manda a revisar la caja antes de repetirlo', async () => {
  onCreate = () => Response.json({ detail: 'Error interno.' }, { status: 500 })
  renderApp('/pagos/dia')
  await screen.findByDisplayValue('10.000')
  await userEvent.click(registerButton())

  expect((await screen.findByRole('alert')).textContent).toContain('revisá la caja del mes en Reportes')
})
