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
    Response.json(String(url).endsWith('/api/members/7') ? ana : [ana]),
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
