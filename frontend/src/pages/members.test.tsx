import { cleanup, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import type { Member } from '../api/members'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const ana: Member = {
  id: 7,
  firstName: 'Ana',
  lastName: 'Gómez',
  phone: '5491130601712',
  dni: null,
  hasPhoto: false,
  incomplete: true,
  billing: { status: 'OVERDUE', statusLabel: 'Vencido', dueDate: '2026-12-01', balance: 15000 },
  birthDate: null,
  email: null,
  notes: null,
  photoConsent: false,
  joinedAt: '2026-11-01',
}

const preview = { periodStart: '2026-12-24', periodEnd: '2027-01-24', total: 55000 }

const fetchMock = vi.fn<typeof fetch>()

/** Parámetros con los que se pidió la lista por última vez. */
function lastListParams() {
  const urls = fetchMock.mock.calls.map(([url]) => String(url)).filter((url) => url.includes('?'))
  return Object.fromEntries(new URL(urls.at(-1) ?? '', 'http://localhost').searchParams)
}

beforeEach(() => {
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (url) =>
    Response.json(/\/(fees|reminders)$/.test(String(url)) ? [] : String(url).endsWith('/api/members/7') ? ana : [ana]),
  )
  clearSession() // también vacía la caché
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

test('la lista muestra nombre, estado, vencimiento y etiquetas', async () => {
  renderApp('/socios')

  const row = await screen.findByRole('link', { name: /Gómez, Ana/ })
  for (const text of ['Vencido', 'Venció el 01/12/2026', 'Con deuda', 'Incompleto']) {
    expect(row.textContent).toContain(text)
  }
})

test('busca al terminar de escribir, combinado con el filtro elegido', async () => {
  renderApp('/socios')
  await screen.findByRole('link', { name: /Gómez, Ana/ })

  await userEvent.click(screen.getByRole('button', { name: 'Vencidos' }))
  await userEvent.type(screen.getByRole('searchbox'), 'gomez')

  await waitFor(() => expect(lastListParams()).toEqual({ search: 'gomez', status: 'OVERDUE' }))
})

test('la ficha muestra los datos y, al volver, la búsqueda sigue puesta', async () => {
  renderApp('/socios?buscar=ana')

  await userEvent.click(await screen.findByRole('link', { name: /Gómez, Ana/ }))
  expect(await screen.findByRole('heading', { name: 'Ana Gómez' })).toBeTruthy()
  expect(screen.getByText('11 3060-1712')).toBeTruthy()
  expect(screen.getByText(/Saldo pendiente/).textContent).toContain('15.000')
  expect(screen.getByText(/falta cargar el DNI/)).toBeTruthy()

  await userEvent.click(screen.getByRole('link', { name: /Volver/ }))
  expect((await screen.findByRole<HTMLInputElement>('searchbox')).value).toBe('ana')
})

test('si el socio no existe muestra el mensaje del backend', async () => {
  fetchMock.mockImplementation(async () =>
    Response.json({ detail: 'No existe un socio activo con id 99.' }, { status: 404 }),
  )
  renderApp('/socios/99')

  expect((await screen.findByRole('alert')).textContent).toContain('No existe un socio activo')
})

/** Requests que modifican datos: método, ruta y cuerpo. */
function writes() {
  return fetchMock.mock.calls
    .filter(([, init]) => init?.method !== 'GET')
    .map(([url, init]) => [init?.method, String(url), JSON.parse((init?.body as string) ?? 'null')])
}

test('alta solo con los obligatorios: los opcionales van vacíos y abre el registro del pago', async () => {
  fetchMock.mockImplementation(async (url) => Response.json(String(url).includes('/fees') ? preview : ana))
  renderApp('/socios/nuevo')

  await userEvent.type(screen.getByLabelText('Nombre'), 'Ana')
  await userEvent.type(screen.getByLabelText('Apellido'), 'Gómez')
  await userEvent.type(screen.getByLabelText('Teléfono (WhatsApp)'), '11 3060-1712')
  await userEvent.type(screen.getByLabelText('DNI'), '30111222')
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))

  expect(await screen.findByRole('heading', { name: 'Registrar pago' })).toBeTruthy()
  const [[method, url, body]] = writes()
  expect([method, url]).toEqual(['POST', '/api/members'])
  expect(body).toMatchObject({ firstName: 'Ana', phone: '11 3060-1712', dni: '30111222', birthDate: null, email: null })
})

test('el alta avisa los campos con errores sin llamar al backend', async () => {
  renderApp('/socios/nuevo')

  await userEvent.type(screen.getByLabelText('DNI'), '123')
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))

  expect(await screen.findByText('El nombre es obligatorio')).toBeTruthy()
  expect(screen.getByText(/7 u 8 números/)).toBeTruthy()
  expect(writes()).toEqual([])
})

test('el alta exige el DNI, pero editar a un socio viejo sin DNI no', async () => {
  renderApp('/socios/nuevo')
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))
  expect(await screen.findByText('El DNI es obligatorio')).toBeTruthy()
  cleanup()

  renderApp('/socios/7/editar')
  await userEvent.click(await screen.findByRole('button', { name: 'Guardar cambios' }))
  expect(await screen.findByRole('heading', { name: 'Ana Gómez' })).toBeTruthy()
  expect(writes()).toMatchObject([['PUT', '/api/members/7', { dni: null }]])
})

test('si el DNI ya existe muestra el aviso y conserva lo escrito', async () => {
  fetchMock.mockImplementation(async () =>
    Response.json({ detail: 'Ya existe un socio con el DNI 30111222.' }, { status: 409 }),
  )
  renderApp('/socios/nuevo')

  await userEvent.type(screen.getByLabelText('Nombre'), 'Ana')
  await userEvent.type(screen.getByLabelText('Apellido'), 'Gómez')
  await userEvent.type(screen.getByLabelText('Teléfono (WhatsApp)'), '1130601712')
  await userEvent.type(screen.getByLabelText('DNI'), '30.111.222')
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))

  expect((await screen.findByRole('alert')).textContent).toContain('Ya existe un socio')
  expect(screen.getByLabelText<HTMLInputElement>('Nombre').value).toBe('Ana')
})

test('al editar se cargan los datos y no se pierde el consentimiento de foto', async () => {
  fetchMock.mockImplementation(async (url) =>
    Response.json(/\/(fees|reminders)$/.test(String(url)) ? [] : { ...ana, photoConsent: true }),
  )
  renderApp('/socios/7/editar')

  await userEvent.type(await screen.findByLabelText('DNI'), '30111222')
  await userEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }))

  expect(await screen.findByRole('heading', { name: 'Ana Gómez' })).toBeTruthy()
  const [[method, url, body]] = writes()
  expect([method, url]).toEqual(['PUT', '/api/members/7'])
  expect(body).toMatchObject({ dni: '30111222', photoConsent: true, joinedAt: '2026-11-01' })
})

test('la baja pide confirmación y vuelve a la lista', async () => {
  renderApp('/socios/7')

  await userEvent.click(await screen.findByRole('button', { name: 'Dar de baja' }))
  expect(writes()).toEqual([])

  fetchMock.mockImplementation(async (_url, init) =>
    init?.method === 'DELETE' ? new Response(null, { status: 204 }) : Response.json([]),
  )
  await userEvent.click(screen.getByRole('button', { name: 'Sí, dar de baja' }))

  expect(await screen.findByText('Todavía no hay socios registrados.')).toBeTruthy()
  expect(writes()).toEqual([['DELETE', '/api/members/7', null]])
})

test('si el DNI es de un socio dado de baja, ofrece reactivarlo y abre el registro del pago', async () => {
  fetchMock.mockImplementation(async (url) =>
    String(url).endsWith('/api/members')
      ? Response.json({ detail: 'Ana Gómez está dado de baja.', inactiveMemberId: 7 }, { status: 409 })
      : Response.json(String(url).includes('/fees') ? preview : ana),
  )
  renderApp('/socios/nuevo')

  await userEvent.type(screen.getByLabelText('Nombre'), 'Ana')
  await userEvent.type(screen.getByLabelText('Apellido'), 'Gómez')
  await userEvent.type(screen.getByLabelText('Teléfono (WhatsApp)'), '1130601712')
  await userEvent.type(screen.getByLabelText('DNI'), '30111222')
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))
  await userEvent.click(await screen.findByRole('button', { name: 'Reactivar socio' }))

  expect(await screen.findByRole('heading', { name: 'Registrar pago' })).toBeTruthy()
  expect(writes().at(-1)).toEqual(['POST', '/api/members/7/reactivate', null])
})
