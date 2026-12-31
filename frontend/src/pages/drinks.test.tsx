import { cleanup, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import type { Drink } from '../api/drinks'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const fetchMock = vi.fn<typeof fetch>()
let drinks: Drink[]
let onWrite: (method: string, body: Record<string, unknown>) => Response

const writes = () =>
  fetchMock.mock.calls
    .filter(([, init]) => init?.method && init.method !== 'GET')
    .map(([url, init]) => [init!.method, String(url), init?.body ? JSON.parse(init.body as string) : null])

const click = (name: string | RegExp) => userEvent.click(screen.getByRole('button', { name }))

beforeEach(() => {
  drinks = [
    { id: 1, name: 'Powerade 1,5 L', price: 3500 },
    { id: 3, name: 'Agua chica', price: 2000 },
  ]
  onWrite = (_, { quantity = 1, amount = 6000 }) =>
    Response.json(
      { id: 9, soldAt: '2026-12-31', drinkName: 'Agua chica', quantity, amount, paymentMethodLabel: 'Efectivo' },
      { status: 201 },
    )
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (url, init) => {
    if (init?.method && init.method !== 'GET') {
      return onWrite(init.method, init.body ? JSON.parse(init.body as string) : {})
    }
    if (String(url).endsWith('/api/drinks')) return Response.json(drinks)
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

test('desde el inicio se venden varias bebidas de la lista', async () => {
  renderApp('/')
  await userEvent.click(screen.getByRole('link', { name: 'Bebida' }))
  const option = await screen.findByLabelText(/Agua chica/)
  // Nada viene elegido, para no cobrar una bebida por error.
  expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Registrar' }).disabled).toBe(true)

  await userEvent.click(option)
  await click('Agregar una')
  await click('Agregar una')
  await click(/^Registrar \$\s6\.000$/)

  expect(await screen.findByRole('heading', { name: 'Bebida registrada' })).toBeTruthy()
  expect(screen.getByText(/3 × Agua chica · Efectivo/)).toBeTruthy()
  expect(writes()).toEqual([['POST', '/api/drink-sales', { paymentMethod: 'CASH', drinkId: 3, quantity: 3 }]])
})

test('cambiar de bebida vuelve la cantidad a uno', async () => {
  renderApp('/pagos/bebida')
  await userEvent.click(await screen.findByLabelText(/Agua chica/))
  await click('Agregar una')
  await userEvent.click(screen.getByLabelText(/Powerade/))

  expect(screen.getByRole('button', { name: /^Registrar \$\s3\.500$/ })).toBeTruthy()
})

test('"Otra" pide el monto', async () => {
  renderApp('/pagos/bebida')
  await userEvent.click(await screen.findByLabelText(/Otra/))
  expect(screen.queryByRole('group', { name: 'Cantidad' })).toBeNull()

  await userEvent.type(screen.getByLabelText('Monto ($)'), '2.8')
  expect(screen.getByText('Ingresá un monto válido, por ejemplo 3.500')).toBeTruthy()
  await userEvent.type(screen.getByLabelText('Monto ($)'), '00')
  await userEvent.click(screen.getByLabelText('Mercado Pago'))
  await click(/^Registrar \$\s2\.800$/)

  await screen.findByRole('heading', { name: 'Bebida registrada' })
  expect(writes()).toEqual([['POST', '/api/drink-sales', { paymentMethod: 'MERCADO_PAGO', amount: 2800 }]])
})

test('en Configuración se cambia un precio', async () => {
  onWrite = (_, body) => {
    drinks = [drinks[0], { ...drinks[1], ...body }]
    return Response.json(drinks[1])
  }
  renderApp('/configuracion?ver=bebidas')
  await userEvent.click(await screen.findByRole('button', { name: 'Editar Agua chica' }))

  const price = screen.getByLabelText<HTMLInputElement>('Precio ($)')
  expect(price.value).toBe('2.000')
  await userEvent.clear(price)
  await click('Guardar')
  expect(screen.getByText('Ingresá el precio, por ejemplo 3.500')).toBeTruthy()
  await userEvent.type(price, '2.200')
  await click('Guardar')

  expect(await screen.findByText(/^\$\s2\.200$/)).toBeTruthy()
  expect(screen.queryByLabelText('Precio ($)')).toBeNull()
  expect(writes()).toEqual([['PUT', '/api/drinks/3', { name: 'Agua chica', price: 2200 }]])
})

test('se agrega una bebida, y si el nombre está repetido lo avisa', async () => {
  onWrite = () => Response.json({ detail: 'Ya hay una bebida con el nombre "Agua chica".' }, { status: 409 })
  renderApp('/configuracion?ver=bebidas')
  await screen.findByRole('region', { name: 'Bebidas' })
  await click('Agregar bebida')
  await userEvent.type(screen.getByLabelText('Nombre'), 'Agua chica')
  await userEvent.type(screen.getByLabelText('Precio ($)'), '2000')
  await click('Guardar')

  expect((await screen.findByRole('alert')).textContent).toContain('Ya hay una bebida')
  expect(writes()).toEqual([['POST', '/api/drinks', { name: 'Agua chica', price: 2000 }]])
})

test('se puede quitar una bebida de la lista', async () => {
  onWrite = () => {
    drinks = drinks.slice(0, 1)
    return new Response(null, { status: 204 })
  }
  renderApp('/configuracion?ver=bebidas')
  await userEvent.click(await screen.findByRole('button', { name: 'Editar Agua chica' }))
  await click('Quitar de la lista')

  const section = within(screen.getByRole('region', { name: 'Bebidas' }))
  await waitFor(() => expect(section.getAllByRole('listitem')).toHaveLength(1))
  expect(writes()).toEqual([['DELETE', '/api/drinks/3', null]])
})
