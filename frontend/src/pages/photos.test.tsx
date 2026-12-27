import { act, cleanup, screen, waitFor } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

const ana = {
  id: 7,
  firstName: 'Ana',
  lastName: 'Gómez',
  phone: '5491130601712',
  dni: '30111222',
  hasPhoto: true,
  incomplete: false,
  billing: { status: 'UP_TO_DATE', statusLabel: 'Al día', dueDate: '2027-01-20', balance: 0 },
  joinedAt: '2026-11-01',
}
const beto = { ...ana, id: 8, firstName: 'Beto', lastName: 'Díaz', hasPhoto: false }

const fetchMock = vi.fn<typeof fetch>()
const createObjectURL = vi.fn(() => 'blob:foto')
const revokeObjectURL = vi.fn()
let photoResponse: () => Response
/** jsdom no tiene IntersectionObserver: esto simula que las fotos entran en la pantalla. */
let scrollIntoView: () => void

const photoRequests = () => fetchMock.mock.calls.filter(([url]) => String(url).endsWith('/photo'))
const photo = () => document.querySelector<HTMLImageElement>('main img')

beforeEach(() => {
  const callbacks: (() => void)[] = []
  scrollIntoView = () => act(() => callbacks.forEach((callback) => callback()))
  vi.stubGlobal(
    'IntersectionObserver',
    class {
      constructor(callback: (entries: { isIntersecting: boolean }[]) => void) {
        callbacks.push(() => callback([{ isIntersecting: true }]))
      }
      observe() {}
      disconnect() {}
    },
  )
  URL.createObjectURL = createObjectURL
  URL.revokeObjectURL = revokeObjectURL
  createObjectURL.mockClear()
  revokeObjectURL.mockClear()

  photoResponse = () => new Response('bytes', { headers: { 'Content-Type': 'image/jpeg' } })
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (input) => {
    const url = String(input)
    if (url.endsWith('/photo')) return photoResponse()
    if (/\/(fees|reminders)$/.test(url)) return Response.json([])
    return Response.json(url.endsWith('/api/members/7') ? ana : [ana, beto])
  })
  clearSession()
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

test('la lista pide solo las fotos que existen, con el token y recién al acercarse a la pantalla', async () => {
  renderApp('/socios')
  await screen.findByRole('link', { name: /Gómez, Ana/ })
  expect(photoRequests()).toEqual([])

  scrollIntoView()

  await waitFor(() => expect(photo()?.src).toBe('blob:foto'))
  expect(photoRequests()).toHaveLength(1)
  const [url, init] = photoRequests()[0]
  expect(url).toBe('/api/members/7/photo')
  expect(new Headers(init?.headers).get('Authorization')).toBe('Bearer token')
})

test('la ficha muestra la foto y libera la memoria al salir', async () => {
  renderApp('/socios/7')
  await screen.findByRole('heading', { name: 'Ana Gómez' })
  scrollIntoView()
  await waitFor(() => expect(photo()).toBeTruthy())
  expect(revokeObjectURL).not.toHaveBeenCalled()

  cleanup()

  expect(revokeObjectURL).toHaveBeenCalledWith('blob:foto')
})

test('si la foto no se puede cargar quedan las iniciales y la pantalla sigue funcionando', async () => {
  photoResponse = () => Response.json({ detail: 'El socio con id 7 no tiene foto.' }, { status: 404 })
  renderApp('/socios/7')
  await screen.findByRole('heading', { name: 'Ana Gómez' })
  scrollIntoView()

  await waitFor(() => expect(photoRequests()).toHaveLength(1))
  expect(photo()).toBeNull()
  expect(screen.getByText('AG')).toBeTruthy()
  expect(screen.queryByRole('alert')).toBeNull()
})
