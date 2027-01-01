import { cleanup, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession } from '../auth/session'
import { addMonths, currentMonth, formatMonth } from '../lib/month'
import { renderApp } from '../test/renderApp'

const previous = addMonths(currentMonth(), -1)

const payer = (memberId: number, changes = {}) => ({
  memberId,
  firstName: 'Ana',
  lastName: `Apellido${memberId}`,
  active: true,
  paidAt: '2026-12-02',
  paymentMethodLabels: ['Efectivo'],
  total: 55000,
  joinedThisMonth: false,
  hasDebt: false,
  ...changes,
})
let payers: ReturnType<typeof payer>[]
let dayPasses: { total: number; items: object[] }
const noDrinks = { total: 0, units: 0, byDrink: [] as object[], items: [] as object[] }
let drinks: typeof noDrinks

const cash = (month: string) => ({
  month,
  total: month === previous ? 60000 : 170000,
  payments: month === previous ? 1 : 3,
  byMethod: [
    { paymentMethod: 'CASH', paymentMethodLabel: 'Efectivo', total: 110000, payments: 2 },
    { paymentMethod: 'TRANSFER', paymentMethodLabel: 'Transferencia', total: 60000, payments: 1 },
    { paymentMethod: 'MERCADO_PAGO', paymentMethodLabel: 'Mercado Pago', total: 0, payments: 0 },
  ],
  payers: month === previous ? [] : payers,
  dayPasses,
  drinks,
})

const debtor = (id: number, lastName: string, daysOverdue: number | null, balance: number) => ({
  daysOverdue,
  member: {
    id,
    firstName: 'Ana',
    lastName,
    incomplete: false,
    billing: { status: 'OVERDUE', statusLabel: 'Vencido', dueDate: '2026-12-01', balance },
  },
})

const movement = (memberId: number, lastName: string, active: boolean) => ({
  memberId,
  firstName: 'Luis',
  lastName,
  date: '2026-12-10',
  active,
  neverPaid: true,
})

const fetchMock = vi.fn<typeof fetch>()
let debtors: ReturnType<typeof debtor>[]

beforeEach(() => {
  payers = []
  dayPasses = { total: 0, items: [] }
  drinks = noDrinks
  debtors = [debtor(1, 'Gómez', 12, 35000), debtor(2, 'Pérez', null, 0), debtor(3, 'Sosa', 0, 5000)]
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (input) => {
    const url = new URL(String(input), 'http://localhost')
    const month = url.searchParams.get('month') ?? ''
    if (url.pathname.endsWith('/cash')) return Response.json(cash(month))
    if (url.pathname.endsWith('/debtors')) return Response.json({ totalBalance: 40000, debtors })
    return Response.json({
      month,
      joined: [movement(4, 'Nuevo', true)],
      returned: [],
      left: [movement(5, 'Sefue', false)],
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

const requests = () => fetchMock.mock.calls.map(([url]) => String(url))

test('la caja abre en el mes actual, con el total y cada medio de pago', async () => {
  renderApp('/reportes')

  const section = within(await screen.findByRole('region', { name: 'Caja del mes' }))
  expect(section.getByText(/170\.000/)).toBeTruthy()
  expect(section.getByText('3 pagos')).toBeTruthy()
  expect(section.getByText('Efectivo').parentElement?.textContent).toContain('110.000')
  expect(section.getByText('Mercado Pago').parentElement?.textContent).toContain('0')
  expect(requests()).toEqual([`/api/reports/cash?month=${currentMonth()}`])
})

test('la caja numera a quienes pagaron, con sus etiquetas y el enlace a la ficha', async () => {
  payers = [
    payer(1, { joinedThisMonth: true }),
    payer(2, { paymentMethodLabels: ['Efectivo', 'Transferencia'], registeredBy: ['juan', 'admin'], hasDebt: true }),
    payer(3, { active: false }),
  ]
  renderApp('/reportes')

  const section = within(await screen.findByRole('region', { name: 'Quiénes pagaron' }))
  expect(section.getByText('3 socios (1 nuevo)')).toBeTruthy()
  const [first, second, third] = section.getAllByRole('listitem')
  expect(first.textContent).toMatch(/^1\.Ana Apellido1Nuevo02\/12 · Efectivo.*55\.000$/)
  expect(second.textContent).toMatch(/^2\.Ana Apellido2Con deuda02\/12 · Efectivo y TransferenciaCobró: juan y admin/)
  expect(within(first).getByRole('link').getAttribute('href')).toBe('/socios/1')
  expect(within(third).queryByRole('link')).toBeNull() // dado de baja: no tiene ficha
})

test('los días sueltos se cuentan aparte y se pueden anular', async () => {
  const items = [
    { id: 7, paidAt: '2026-12-03', amount: 10000, paymentMethodLabel: 'Efectivo', registeredBy: 'juan' },
    { id: 8, paidAt: '2026-12-09', amount: 10000, paymentMethodLabel: 'Transferencia' },
  ]
  dayPasses = { total: 20000, items }
  renderApp('/reportes')

  const section = within(await screen.findByRole('region', { name: 'Días sueltos' }))
  expect(section.getByText(/^Días sueltos: 2 · \$\s20\.000$/)).toBeTruthy()
  await userEvent.click(section.getByText(/^Días sueltos/))
  expect(section.getAllByText(/^Cobró:/).map((element) => element.textContent)).toEqual(['Cobró: juan'])
  await userEvent.click(section.getByRole('button', { name: /del 09\/12\/2026/ }))
  await userEvent.type(section.getByLabelText('Motivo de la anulación'), 'Repetido')
  dayPasses = { total: 10000, items: items.slice(0, 1) }
  await userEvent.click(section.getByRole('button', { name: 'Anular pago' }))

  expect(await section.findByText(/^Días sueltos: 1 · \$\s10\.000$/)).toBeTruthy()
  const [url, init] = fetchMock.mock.calls.find(([, options]) => options?.method === 'POST')!
  expect(url).toBe('/api/day-passes/8/void')
  expect(JSON.parse(init?.body as string)).toEqual({ reason: 'Repetido' })
})

test('las bebidas se resumen por tipo, con las últimas ventas para poder anularlas', async () => {
  const items = Array.from({ length: 7 }, (_, index) => ({
    id: 20 - index,
    soldAt: '2026-12-09',
    drinkName: 'Agua chica',
    quantity: index === 0 ? 2 : 1,
    amount: index === 0 ? 4000 : 2000,
    paymentMethodLabel: 'Efectivo',
  }))
  drinks = { total: 16000, units: 8, byDrink: [{ drinkName: 'Agua chica', units: 8, total: 16000 }], items }
  renderApp('/reportes')

  const section = within(await screen.findByRole('region', { name: 'Bebidas' }))
  await userEvent.click(section.getByText(/^Bebidas: 8 · \$\s16\.000$/))
  expect(section.getByRole('list', { name: 'Por bebida' }).textContent).toMatch(/^8 × Agua chica\$\s16\.000$/)
  const sales = within(section.getByRole('list', { name: 'Ventas' }))
  expect(sales.getAllByRole('listitem')).toHaveLength(5)
  await userEvent.click(section.getByRole('button', { name: 'Ver las 7 ventas' }))
  expect(sales.getAllByRole('listitem')).toHaveLength(7)

  await userEvent.click(sales.getByRole('button', { name: 'Anular 2 × Agua chica del 09/12/2026' }))
  await userEvent.type(sales.getByLabelText('Motivo de la anulación'), 'Era una')
  await userEvent.click(sales.getByRole('button', { name: 'Anular pago' }))
  const post = fetchMock.mock.calls.find(([, options]) => options?.method === 'POST')!
  expect(post[0]).toBe('/api/drink-sales/20/void')
})

test('sin días sueltos ni bebidas en el mes no se muestran sus secciones', async () => {
  renderApp('/reportes')

  await screen.findByRole('region', { name: 'Caja del mes' })
  expect(screen.queryByRole('region', { name: 'Días sueltos' })).toBeNull()
  expect(screen.queryByRole('region', { name: 'Bebidas' })).toBeNull()
})

test('si pagaron muchos muestra los primeros 10 y permite ver todos', async () => {
  payers = Array.from({ length: 12 }, (_, index) => payer(index + 1))
  renderApp('/reportes')

  const section = within(await screen.findByRole('region', { name: 'Quiénes pagaron' }))
  expect(section.getAllByRole('listitem')).toHaveLength(10)
  await userEvent.click(section.getByRole('button', { name: 'Ver los 12' }))
  expect(section.getAllByRole('listitem')).toHaveLength(12)
  expect(section.queryByRole('button')).toBeNull()
})

test('se puede ir a meses anteriores, pero no al futuro', async () => {
  renderApp('/reportes')
  const next = await screen.findByRole<HTMLButtonElement>('button', { name: 'Mes siguiente' })
  expect(next.disabled).toBe(true)

  await userEvent.click(screen.getByRole('button', { name: 'Mes anterior' }))

  expect(await screen.findByText(formatMonth(previous))).toBeTruthy()
  expect(await screen.findByText('1 pago', { selector: 'section > p' })).toBeTruthy()
  expect(requests().at(-1)).toBe(`/api/reports/cash?month=${previous}`)
  expect(next.disabled).toBe(false)
})

test('los pagos pendientes muestran el atraso y lo que deben, sin selector de mes', async () => {
  renderApp('/reportes')
  await userEvent.click(screen.getByRole('button', { name: 'Pagos pendientes' }))

  const gomez = await screen.findByRole('link', { name: /Gómez, Ana/ })
  expect(gomez.textContent).toContain('12 días de atraso')
  expect(gomez.textContent).toContain('35.000')
  const perez = screen.getByRole('link', { name: /Pérez, Ana/ })
  expect(perez.textContent).toContain('Sin pagos registrados')
  expect(perez.textContent).not.toContain('Debe')
  expect(screen.getByRole('link', { name: /Sosa, Ana/ }).textContent).toContain('Cuota vigente')
  expect(screen.getByText(/40\.000/)).toBeTruthy()
  expect(screen.queryByRole('button', { name: 'Mes anterior' })).toBeNull()
})

test('sin pagos pendientes, lo dice', async () => {
  debtors = []
  renderApp('/reportes?ver=pendientes')

  expect(await screen.findByText('No hay socios vencidos ni con deuda.')).toBeTruthy()
})

test('altas y bajas: solo se puede abrir la ficha de los socios activos', async () => {
  renderApp(`/reportes?ver=movimientos&mes=${previous}`)

  expect(await screen.findByRole('link', { name: 'Nuevo, Luis' })).toBeTruthy()
  expect(screen.getByText('Sefue, Luis')).toBeTruthy()
  expect(screen.queryByRole('link', { name: 'Sefue, Luis' })).toBeNull()
  expect(screen.queryByRole('region', { name: 'Volvieron' })).toBeNull()
  // "Sin pagos" se muestra solo en las altas.
  expect(within(screen.getByRole('region', { name: 'Altas' })).getByText('Sin pagos')).toBeTruthy()
  expect(within(screen.getByRole('region', { name: 'Bajas' })).queryByText('Sin pagos')).toBeNull()
  expect(requests()).toEqual([`/api/reports/members-movement?month=${previous}`])
})

test('un mes inválido o futuro en la URL usa el actual', async () => {
  renderApp('/reportes?mes=2999-01')

  await screen.findByRole('region', { name: 'Caja del mes' })
  expect(requests()).toEqual([`/api/reports/cash?month=${currentMonth()}`])
})
