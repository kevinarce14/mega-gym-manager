import { cleanup, screen, waitFor, within } from '@testing-library/react'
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
  billing: { status: 'UP_TO_DATE', statusLabel: 'Al día', dueDate: '2027-01-24', balance: 45000 },
  joinedAt: '2026-11-01',
}

const payment = (id: number, amount: number) => ({
  id,
  paidAt: '2026-11-24',
  amount,
  paymentMethodLabel: 'Efectivo',
  voided: false,
  voidReason: null,
})

// De la más nueva a la más vieja, como las devuelve el backend.
const newerFee = {
  id: 2,
  periodStart: '2026-12-24',
  periodEnd: '2027-01-24',
  amountDue: 55000,
  paidAmount: 20000,
  balance: 35000,
  status: 'PARTIAL',
  payments: [payment(21, 20000)],
}
const olderFee = {
  id: 1,
  periodStart: '2026-11-24',
  periodEnd: '2026-12-24',
  amountDue: 55000,
  paidAmount: 45000,
  balance: 10000,
  status: 'PARTIAL',
  payments: [
    { ...payment(11, 45000), registeredBy: 'juan' },
    { ...payment(12, 9999), voided: true, voidReason: 'No llegó la transferencia' },
  ],
}

const fetchMock = vi.fn<typeof fetch>()
let onWrite: () => Response

function writes() {
  return fetchMock.mock.calls
    .filter(([, init]) => init?.method === 'POST')
    .map(([url, init]) => [String(url), JSON.parse(init?.body as string)])
}

const history = () => screen.findByRole('region', { name: 'Cuotas y pagos' })

beforeEach(() => {
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  onWrite = () => Response.json(olderFee)
  fetchMock.mockImplementation(async (url, init) => {
    if (init?.method === 'POST') return onWrite()
    if (String(url).endsWith('/reminders')) return Response.json([])
    return Response.json(String(url).endsWith('/fees') ? [newerFee, olderFee] : ana)
  })
  clearSession()
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

test('la ficha muestra las cuotas con sus pagos, y los anulados con su motivo', async () => {
  renderApp('/socios/7')

  const section = within(await history())
  expect(await section.findByText('24/12/2026 al 24/01/2027')).toBeTruthy()
  expect(section.getByText(/Falta pagar/, { selector: 'li:first-child > p' }).textContent).toContain('35.000')
  expect(section.getByText('Pago anulado: No llegó la transferencia')).toBeTruthy()
  // Solo el pago que guardó quién lo cobró muestra el nombre.
  expect(section.getAllByText(/^Cobró:/).map((element) => element.textContent)).toEqual(['Cobró: juan'])
  // Los dos pagos vigentes se pueden anular; el ya anulado, no.
  expect(section.getAllByRole('button', { name: /^Anular el pago/ })).toHaveLength(2)
})

test('cobrar el saldo empieza por la cuota más vieja e informa lo que falta en total', async () => {
  renderApp('/socios/7')

  await userEvent.click(await screen.findByRole('link', { name: 'Cobrar saldo' }))
  expect((await screen.findByLabelText<HTMLInputElement>('Monto entregado ($)')).value).toBe('10.000')
  await userEvent.click(screen.getByLabelText('Transferencia'))
  await userEvent.click(screen.getByRole('button', { name: 'Cobrar saldo' }))

  expect(await screen.findByRole('heading', { name: 'Pago registrado' })).toBeTruthy()
  expect(writes()).toMatchObject([['/api/fees/1/payments', { paymentMethod: 'TRANSFER', amount: 10000 }]])
  expect(screen.getByText(/Queda debiendo/).textContent).toContain('35.000')
})

test('no deja cobrar más que el saldo', async () => {
  renderApp('/socios/7/saldo')

  const input = await screen.findByLabelText<HTMLInputElement>('Monto entregado ($)')
  await userEvent.clear(input)
  await userEvent.type(input, '10.001')
  await userEvent.click(screen.getByRole('button', { name: 'Cobrar saldo' }))

  expect(screen.getByText(/Supera el saldo/)).toBeTruthy()
  expect(writes()).toEqual([])
})

test('anular un pago exige el motivo y actualiza la ficha', async () => {
  renderApp('/socios/7')
  await userEvent.click(await screen.findByRole('button', { name: /^Anular el pago de .*20\.000/ }))

  await userEvent.click(screen.getByRole('button', { name: 'Anular pago' }))
  expect(screen.getByText('Indicá el motivo')).toBeTruthy()
  expect(writes()).toEqual([])

  const readsBefore = fetchMock.mock.calls.length
  await userEvent.type(screen.getByLabelText('Motivo de la anulación'), 'Socio equivocado')
  await userEvent.click(screen.getByRole('button', { name: 'Anular pago' }))

  await waitFor(() => expect(writes()).toEqual([['/api/payments/21/void', { reason: 'Socio equivocado' }]]))
  // Además del POST, vuelve a pedir la ficha, los recordatorios y el historial.
  await waitFor(() => expect(fetchMock.mock.calls.length).toBe(readsBefore + 4))
})

test('si no se puede anular, muestra el motivo del backend', async () => {
  onWrite = () =>
    Response.json({ detail: 'El socio tiene cuotas posteriores.' }, { status: 400 })
  renderApp('/socios/7')

  await userEvent.click(await screen.findByRole('button', { name: /^Anular el pago de .*45\.000/ }))
  await userEvent.type(screen.getByLabelText('Motivo de la anulación'), 'Error')
  await userEvent.click(screen.getByRole('button', { name: 'Anular pago' }))

  expect((await screen.findByRole('alert')).textContent).toContain('cuotas posteriores')
})
