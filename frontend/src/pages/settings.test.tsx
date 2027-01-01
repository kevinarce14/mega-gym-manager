import { cleanup, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession } from '../auth/session'
import { todayIso } from '../lib/format'
import { renderApp } from '../test/renderApp'

const initial = {
  gymName: 'MEGA GYM',
  dueSoonDays: 3,
  inactiveAfterMonths: 2,
  reminderBeforeDays: 3,
  reminderOverdueAfterDays: 3,
  reminderOverdueUntilDays: 10,
  beforeMessage: 'Hola {nombre}, vence el {fecha}',
  dueMessage: 'Hoy vence, {nombre}',
  overdueMessage: 'Venció el {fecha}',
  balanceMessage: 'Debés {saldo} en {gimnasio}',
}

const price = (id: number, paymentMethod: string, paymentMethodLabel: string, amount: number, validFrom: string) => ({
  id,
  paymentMethod,
  paymentMethodLabel,
  amount,
  validFrom,
})

// Como las devuelve el backend: de la más nueva a la más vieja.
const history = [
  price(6, 'CASH', 'Efectivo', 70000, '2999-01-01'),
  price(5, 'CASH', 'Efectivo', 77777, '2999-01-01'),
  price(4, 'CASH', 'Efectivo', 58000, '2026-12-10'),
  price(1, 'CASH', 'Efectivo', 55000, '2026-12-01'),
  price(2, 'TRANSFER', 'Transferencia', 60000, '2026-12-01'),
]

const dayPrices = [
  { id: 2, amount: 12000, validFrom: '2999-01-01' },
  { id: 1, amount: 10000, validFrom: '2026-12-01' },
]

const fetchMock = vi.fn<typeof fetch>()
let onWrite: (body: Record<string, unknown>) => Response

const writes = () =>
  fetchMock.mock.calls
    .filter(([, init]) => init?.method === 'PUT' || init?.method === 'POST')
    .map(([url, init]) => [String(url), JSON.parse(init?.body as string)])

async function retype(label: string | RegExp, text: string) {
  const input = await screen.findByLabelText(label)
  await userEvent.clear(input)
  // "{" es especial para user-event: se escapa duplicándola.
  await userEvent.type(input, text.replaceAll('{', '{{'))
}

const click = (name: string) => userEvent.click(screen.getByRole('button', { name }))

beforeEach(() => {
  onWrite = (body) => Response.json(body)
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (input, init) => {
    if (init?.body) return onWrite(JSON.parse(init.body as string))
    if (String(input).endsWith('/api/day-passes/prices')) return Response.json(dayPrices)
    return Response.json(String(input).endsWith('/api/prices/history') ? history : initial)
  })
  clearSession()
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

test('el menú solo ofrece precios, bebidas, mensajes y empleados', async () => {
  renderApp('/configuracion')

  const menu = within(await screen.findByRole('group', { name: 'Elegir sección' }))
  expect(menu.getAllByRole('button').map((button) => button.textContent)).toEqual(['Precios', 'Bebidas', 'Mensajes', 'Empleados'])
})

test('muestra el precio vigente de cada medio y los cambios programados', async () => {
  renderApp('/configuracion')

  const section = within(await screen.findByRole('region', { name: 'Precios vigentes' }))
  expect(section.getByText('Efectivo').closest('li')?.textContent).toMatch(/58\.000/)
  expect(section.getByText('Transferencia').closest('li')?.textContent).toMatch(/60\.000/)
  expect(section.getByText('Mercado Pago').closest('li')?.textContent).toContain('Sin precio')
  // Hay dos para la misma fecha: vale el último cargado.
  expect(section.getByText(/desde el 01\/01\/2999/).textContent).toMatch(/70\.000/)
})

test('cargar un precio nuevo lo confirma y vacía el campo', async () => {
  onWrite = (body) => Response.json({ ...body, id: 9, paymentMethodLabel: 'Transferencia' }, { status: 201 })
  renderApp('/configuracion')

  await userEvent.click(await screen.findByLabelText('Transferencia'))
  await retype('Precio nuevo ($)', '65.000')
  await click('Guardar precio')

  expect((await screen.findByRole('status')).textContent).toMatch(/Transferencia: .*65\.000 desde hoy/)
  expect(writes()).toEqual([['/api/prices', { paymentMethod: 'TRANSFER', amount: 65000, validFrom: todayIso() }]])
  expect((screen.getByLabelText('Precio nuevo ($)') as HTMLInputElement).value).toBe('')
})

test('el precio por día se cambia aparte del precio de la cuota', async () => {
  onWrite = (body) => Response.json({ ...body, id: 3 }, { status: 201 })
  renderApp('/configuracion')

  const section = within(await screen.findByRole('region', { name: 'Precio por día' }))
  expect(section.getByText(/^\$\s10\.000$/)).toBeTruthy()
  expect(section.getByText(/Próximo cambio: .*12\.000 desde el 01\/01\/2999/)).toBeTruthy()
  await click('Guardar precio por día')
  expect(section.getByText('Ingresá el precio, por ejemplo 10.000')).toBeTruthy()

  await retype('Precio por día nuevo ($)', '11.000')
  await click('Guardar precio por día')

  expect((await section.findByRole('status')).textContent).toMatch(/11\.000 desde hoy/)
  expect(writes()).toEqual([['/api/day-passes/prices', { amount: 11000, validFrom: todayIso() }]])
})

test.each(['', '0', '60.00'])('no acepta "%s" como precio', async (text) => {
  renderApp('/configuracion')
  const input = await screen.findByLabelText('Precio nuevo ($)')
  if (text) await userEvent.type(input, text)
  await click('Guardar precio')

  expect(screen.getByText('Ingresá el precio, por ejemplo 60.000')).toBeTruthy()
  expect(writes()).toEqual([])
})

test('los mensajes tienen vista previa y se guardan sin tocar el resto de la configuración', async () => {
  renderApp('/configuracion?ver=mensajes')

  await retype('Saldo pendiente', '{nombre}, te faltan {saldo}')
  expect(screen.getByText(/Ana, te faltan \$15\.000/)).toBeTruthy()
  await click('Guardar mensajes')

  expect((await screen.findByRole('status')).textContent).toContain('Mensajes guardados')
  expect(writes()).toEqual([['/api/settings', { ...initial, balanceMessage: '{nombre}, te faltan {saldo}' }]])
})

test('no deja guardar un mensaje con una variable mal escrita', async () => {
  renderApp('/configuracion?ver=mensajes')

  await retype('El día que vence', 'Hola {nombr}')
  await click('Guardar mensajes')

  expect(await screen.findByText(/Revisá las llaves/)).toBeTruthy()
  expect(writes()).toEqual([])
})

test('los días se guardan como números', async () => {
  renderApp('/configuracion?ver=dias')

  await retype(/^"Inactivo"/, '1')
  await click('Guardar cambios')

  expect((await screen.findByRole('status')).textContent).toContain('Cambios guardados')
  expect(writes()).toEqual([['/api/settings', { ...initial, inactiveAfterMonths: 1 }]])
})

test('avisa si un valor está fuera de rango o los días de aviso se contradicen', async () => {
  renderApp('/configuracion?ver=dias')

  await retype(/^"Por vencer"/, '16')
  await click('Guardar cambios')
  expect(await screen.findByText('Ingresá un número del 0 al 15')).toBeTruthy()

  await retype(/^"Por vencer"/, '3')
  await retype(/^Dejar de sugerirlo/, '2')
  await click('Guardar cambios')
  expect(await screen.findByText('No puede ser menor que el campo anterior')).toBeTruthy()
  expect(writes()).toEqual([])
})

test('cambiar la contraseña pide repetirla y vacía los campos', async () => {
  onWrite = () => new Response(null, { status: 204 })
  renderApp('/configuracion?ver=clave')

  await retype('Contraseña actual', 'clave-vieja')
  await retype('Contraseña nueva', 'clave-nueva')
  await retype('Repetir la contraseña nueva', 'otra-cosa')
  await click('Cambiar contraseña')
  expect(await screen.findByText('Las contraseñas no coinciden')).toBeTruthy()
  expect(writes()).toEqual([])

  await retype('Repetir la contraseña nueva', 'clave-nueva')
  await click('Cambiar contraseña')
  expect((await screen.findByRole('status')).textContent).toContain('Contraseña cambiada')
  expect(writes()).toEqual([
    ['/api/auth/password', { currentPassword: 'clave-vieja', newPassword: 'clave-nueva' }],
  ])
  expect((screen.getByLabelText('Contraseña actual') as HTMLInputElement).value).toBe('')
})

test('si la contraseña actual está mal, muestra el mensaje del backend', async () => {
  onWrite = () => Response.json({ detail: 'La contraseña actual no es correcta.' }, { status: 400 })
  renderApp('/configuracion?ver=clave')

  await retype('Contraseña actual', 'no-es-esta')
  await retype('Contraseña nueva', 'clave-nueva')
  await retype('Repetir la contraseña nueva', 'clave-nueva')
  await click('Cambiar contraseña')

  await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('La contraseña actual no es correcta.'))
})
