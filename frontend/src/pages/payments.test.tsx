import { cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const ana = {
  id: 7,
  firstName: 'Ana',
  lastName: 'Gómez',
  phone: '5491130601712',
  dni: '30111222',
  incomplete: false,
  billing: { status: 'OVERDUE', statusLabel: 'Vencido', dueDate: '2026-12-01', balance: 0 },
  joinedAt: '2026-11-01',
}

const PRICES: Record<string, number> = { CASH: 55000, TRANSFER: 60000 }

const fetchMock = vi.fn<typeof fetch>()

/** Respuesta al registrar el pago. Cada test la puede cambiar. */
let onCreate: (body: { amount: number }) => Response | Promise<Response>

/** Cuerpos enviados al registrar. */
function created() {
  return fetchMock.mock.calls
    .filter(([, init]) => init?.method === 'POST')
    .map(([, init]) => JSON.parse(init?.body as string))
}

const amountInput = () => screen.getByLabelText<HTMLInputElement>('Monto entregado ($)')
const submit = () => userEvent.click(screen.getByRole('button', { name: 'Registrar pago' }))

beforeEach(() => {
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  onCreate = ({ amount }) =>
    Response.json([{ id: 1, periodEnd: '2027-01-24', paidAmount: amount, balance: 55000 - amount }])
  fetchMock.mockImplementation(async (input, init) => {
    const url = new URL(String(input), 'http://localhost')
    if (init?.method === 'POST') return onCreate(JSON.parse(init.body as string))
    if (url.pathname.endsWith('/preview')) {
      const total = PRICES[url.searchParams.get('paymentMethod')!] * Number(url.searchParams.get('months'))
      return Response.json({ periodStart: '2026-12-24', periodEnd: '2027-01-24', total })
    }
    if (url.pathname === '/api/dashboard') {
      const members = { upToDate: 0, dueSoon: 0, overdue: 1, inactive: 0, withDebt: 0, incomplete: 0 }
      return Response.json({ members, reminders: [] })
    }
    return Response.json(url.pathname.endsWith('/7') ? ana : [ana])
  })
  clearSession()
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

test('desde el inicio: elegir socio, registrar el monto sugerido y ver la confirmación', async () => {
  renderApp('/')

  await userEvent.click(screen.getByRole('link', { name: 'Registrar pago' }))
  await userEvent.click(await screen.findByRole('link', { name: /Gómez, Ana/ }))
  await waitFor(() => expect(amountInput().value).toBe('55.000'))
  expect(screen.getByText('24/01/2027')).toBeTruthy()
  await submit()

  expect(await screen.findByRole('heading', { name: 'Pago registrado' })).toBeTruthy()
  expect(created()).toMatchObject([{ paymentMethod: 'CASH', months: 1, amount: 55000 }])
  expect(screen.queryByText(/Queda debiendo/)).toBeNull()
})

test('si quien paga no está, se lo registra con lo buscado y se sigue con su pago', async () => {
  const respond = fetchMock.getMockImplementation()!
  fetchMock.mockImplementation(async (input, init) => {
    const url = String(input)
    if (url.endsWith('/api/members') && init?.method === 'POST') return Response.json(ana, { status: 201 })
    if (url.endsWith('/photo-consents')) return Response.json({ accepted: false, decidedOn: '2026-12-24', createdAt: '2026-12-24T12:00:00Z' })
    if (url.includes('search=')) return Response.json([])
    return respond(input, init)
  })
  renderApp('/pagos/nuevo')
  await screen.findByRole('link', { name: /Gómez, Ana/ })
  expect(screen.queryByRole('link', { name: 'Registrar socio nuevo' })).toBeNull()

  await userEvent.type(screen.getByRole('searchbox'), 'ana gómez')
  await userEvent.click(await screen.findByRole('link', { name: 'Registrar socio nuevo' }))
  expect(screen.getByLabelText<HTMLInputElement>('Nombre').value).toBe('Ana')
  expect(screen.getByLabelText<HTMLInputElement>('Apellido').value).toBe('Gómez')
  await userEvent.type(screen.getByLabelText('DNI'), '30111222')
  await userEvent.type(screen.getByLabelText('Teléfono (WhatsApp)'), '1130601712')
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))
  await userEvent.click(await screen.findByRole('button', { name: 'El socio no quiso foto' }))

  expect(await screen.findByRole('heading', { name: 'Registrar pago' })).toBeTruthy()
  await waitFor(() => expect(amountInput().value).toBe('55.000'))
  expect(screen.getAllByRole('radio').map((radio) => radio.closest('label')?.textContent)).toEqual([
    'Efectivo',
    'Mercado Pago',
    'Transferencia',
  ])
})

test('cambiar el medio o los meses actualiza el monto, aunque se haya editado', async () => {
  renderApp('/socios/7/pago')
  await waitFor(() => expect(amountInput().value).toBe('55.000'))

  await userEvent.clear(amountInput())
  await userEvent.type(amountInput(), '20000')
  await userEvent.click(screen.getByLabelText('Transferencia'))
  await userEvent.click(screen.getByRole('button', { name: 'Agregar un mes' }))

  await waitFor(() => expect(amountInput().value).toBe('120.000'))
})

test('un pago parcial avisa el saldo antes y después de registrar', async () => {
  renderApp('/socios/7/pago')
  await waitFor(() => expect(amountInput().value).toBe('55.000'))

  await userEvent.clear(amountInput())
  await userEvent.type(amountInput(), '20.000')
  expect(screen.getByText(/Queda debiendo/).textContent).toContain('35.000')
  await submit()

  await screen.findByRole('heading', { name: 'Pago registrado' })
  expect(created()).toMatchObject([{ amount: 20000 }])
  expect(screen.getByText(/Queda debiendo/).textContent).toContain('35.000')
})

test.each(['60.000', '0', '5.50', 'abc'])('no registra el monto "%s"', async (text) => {
  renderApp('/socios/7/pago')
  await waitFor(() => expect(amountInput().value).toBe('55.000'))

  await userEvent.clear(amountInput())
  await userEvent.type(amountInput(), text)
  await submit()

  expect(amountInput().getAttribute('aria-invalid')).toBe('true')
  expect(created()).toEqual([])
})

test('si se corta la conexión al registrar, avisa que revise antes de reintentar', async () => {
  onCreate = () => Promise.reject(new TypeError('Failed to fetch'))
  renderApp('/socios/7/pago')
  await waitFor(() => expect(amountInput().value).toBe('55.000'))

  await submit()

  expect((await screen.findByRole('alert')).textContent).toContain('Antes de reintentar')
  expect(created()).toHaveLength(1)
})
