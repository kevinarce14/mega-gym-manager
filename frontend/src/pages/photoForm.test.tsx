import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession } from '../auth/session'
import type { PhotoConsent } from '../api/consents'
import { renderApp } from '../test/renderApp'

// jsdom no dibuja imágenes: el recorte real se prueba en el navegador.
const cropped = new Blob(['recortada'], { type: 'image/jpeg' })
vi.mock('../lib/photoCrop', async (importOriginal) => ({
  ...(await importOriginal<object>()),
  renderCrop: async () => cropped,
}))

const accepted: PhotoConsent = {
  accepted: true,
  decidedOn: '2026-12-29',
  method: 'DIGITAL',
  guardianName: null,
  guardianDni: null,
  createdAt: '2026-12-29T15:00:00Z',
}
const ana = {
  id: 7,
  firstName: 'Ana',
  lastName: 'Gómez',
  phone: '5491130601712',
  dni: '30111222',
  hasPhoto: true,
  photoConsent: accepted as PhotoConsent | null,
  incomplete: false,
  billing: { status: 'UP_TO_DATE', statusLabel: 'Al día', dueDate: '2027-01-20', balance: 0 },
  birthDate: null as string | null,
  email: null,
  notes: null,
  joinedAt: '2026-11-01',
}
const preview = { periodStart: '2026-12-26', periodEnd: '2027-01-26', total: 55000 }

const fetchMock = vi.fn<typeof fetch>()
let member: typeof ana
let rejectPhoto: boolean

/** Requests que modifican datos, en orden. */
const writes = () =>
  fetchMock.mock.calls.filter(([, init]) => init?.method !== 'GET').map(([url, init]) => `${init?.method} ${String(url)}`)

beforeEach(() => {
  member = ana
  rejectPhoto = false
  HTMLDialogElement.prototype.showModal = function () {
    this.open = true
  }
  URL.createObjectURL = () => 'blob:foto'
  URL.revokeObjectURL = () => {}
  vi.stubGlobal(
    'IntersectionObserver',
    class {
      observe() {}
      disconnect() {}
    },
  )
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (input, init) => {
    const url = String(input)
    if (url.endsWith('/photo')) {
      return rejectPhoto
        ? Response.json({ detail: 'La foto es demasiado pesada.' }, { status: 400 })
        : new Response(null, { status: 204 })
    }
    if (url.endsWith('/consent-links')) return Response.json({ token: 'codigo', minor: false }, { status: 201 })
    if (url.endsWith('/photo-consents')) {
      const { accepted: hasAccepted } = JSON.parse(init!.body as string)
      const photoConsent = { ...accepted, accepted: hasAccepted, createdAt: '2026-12-29T16:00:00Z' }
      member = { ...member, photoConsent, hasPhoto: member.hasPhoto && hasAccepted }
      return Response.json(photoConsent, { status: 201 })
    }
    if (init?.method === 'DELETE') return new Response(null, { status: 204 })
    if (url.includes('/fees/preview')) return Response.json(preview)
    if (/\/(fees|reminders)$/.test(url)) return Response.json([])
    return Response.json(url.includes('?') ? [member] : member)
  })
  clearSession()
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

const lastBody = () => JSON.parse(fetchMock.mock.calls.filter(([, init]) => init?.method !== 'GET').at(-1)![1]!.body as string)

async function choosePhoto(label: string) {
  await userEvent.upload(await screen.findByLabelText(label), new File(['original'], 'cara.jpg', { type: 'image/jpeg' }))
  fireEvent.load(screen.getByRole('dialog').querySelector('img')!)
  await userEvent.click(screen.getByRole('button', { name: 'Usar esta foto' }))
}

/** Completa el alta y llega al paso de la foto, sin permiso todavía. */
async function registerMember() {
  member = { ...ana, hasPhoto: false, photoConsent: null }
  renderApp('/socios/nuevo')
  await userEvent.type(screen.getByLabelText('Nombre'), 'Ana')
  await userEvent.type(screen.getByLabelText('Apellido'), 'Gómez')
  await userEvent.type(screen.getByLabelText('DNI'), '30111222')
  await userEvent.type(screen.getByLabelText('Teléfono (WhatsApp)'), '1130601712')
  document.documentElement.scrollTop = 500
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))
  await screen.findByRole('heading', { name: 'Foto del socio' })
  await waitFor(() => expect(document.documentElement.scrollTop).toBe(0))
  expect(screen.queryByLabelText('Sacar foto')).toBeNull() // sin permiso no se puede
}

test('alta con QR: espera la respuesta del socio, habilita la cámara y sigue con el pago', async () => {
  await registerMember()
  await userEvent.click(screen.getByRole('button', { name: 'Mostrar el código QR' }))
  expect(await screen.findByRole('img', { name: 'Código QR para el socio' })).toBeTruthy()
  const whatsapp = screen.getByRole<HTMLAnchorElement>('link', { name: 'Mandárselo por WhatsApp' }).href
  expect(whatsapp).toContain('https://wa.me/5491130601712?text=')
  expect(decodeURIComponent(whatsapp)).toContain('/permiso#codigo')

  member = { ...member, photoConsent: accepted } // el socio aceptó desde su teléfono

  expect((await screen.findByLabelText('Sacar foto', {}, { timeout: 5000 })).getAttribute('capture')).toBe('environment')
  expect(screen.getByText(/Aceptó el 29\/12\/2026 desde su teléfono/)).toBeTruthy()
  await choosePhoto('Sacar foto')

  expect(await screen.findByRole('heading', { name: 'Registrar pago' })).toBeTruthy()
  expect(writes()).toEqual(['POST /api/members', 'POST /api/members/7/consent-links', 'PUT /api/members/7/photo'])
  const init = fetchMock.mock.calls.find(([url]) => String(url).endsWith('/photo'))?.[1]
  const sent = (init!.body as FormData).get('file') as File
  expect([sent.type, sent.size]).toEqual([cropped.type, cropped.size])
  expect(new Headers(init?.headers).has('Content-Type')).toBe(false) // lo pone el navegador
}, 15_000)

test('si el socio no quiso foto queda anotado y sigue con el pago', async () => {
  await registerMember()
  await userEvent.click(screen.getByRole('button', { name: 'El socio no quiso foto' }))

  expect(await screen.findByRole('heading', { name: 'Registrar pago' })).toBeTruthy()
  expect(lastBody()).toEqual({ accepted: false })
})

test('por un menor, la hoja lleva los datos del adulto', async () => {
  member = { ...ana, hasPhoto: false, photoConsent: null, birthDate: '2015-01-01' }
  renderApp('/socios/7/foto')
  expect(await screen.findByText(/tiene que aceptar un adulto/)).toBeTruthy()
  await userEvent.click(screen.getByRole('button', { name: 'El adulto firmó la hoja' }))
  await userEvent.type(screen.getByLabelText('Nombre y apellido del adulto'), 'Rosa Gómez')
  await userEvent.type(screen.getByLabelText('DNI del adulto'), '20111222')
  await userEvent.click(screen.getByRole('button', { name: 'Guardar' }))

  expect(await screen.findByLabelText('Sacar foto')).toBeTruthy()
  expect(lastBody()).toMatchObject({ accepted: true, guardianName: 'Rosa Gómez', guardianDni: '20111222' })
})

test('si falla la foto se puede reintentar sin sacarla de nuevo, o seguir sin ella', async () => {
  rejectPhoto = true
  member = { ...ana, hasPhoto: false }
  renderApp('/socios/7/foto')
  await choosePhoto('Sacar foto')
  expect((await screen.findByRole('alert')).textContent).toContain('demasiado pesada')
  expect(screen.getByRole('button', { name: 'Seguir sin la foto' })).toBeTruthy()

  rejectPhoto = false
  await userEvent.click(screen.getByRole('button', { name: 'Reintentar con la misma foto' }))

  expect(await screen.findByRole('heading', { name: 'Ana Gómez' })).toBeTruthy() // la ficha
})

test('si retira su permiso pide confirmar y queda anotado', async () => {
  renderApp('/socios/7/foto')
  await userEvent.click(await screen.findByRole('button', { name: 'El socio ya no quiere foto' }))
  expect(screen.getByText(/y la foto se borra/)).toBeTruthy()
  expect(writes()).toEqual([])

  await userEvent.click(screen.getByRole('button', { name: 'Sí, retiró su permiso' }))

  expect(await screen.findByRole('heading', { name: 'Ana Gómez' })).toBeTruthy()
  expect(writes()).toEqual(['POST /api/members/7/photo-consents']) // la foto la borra el backend
})

test('quitar la foto la borra y conserva el permiso', async () => {
  renderApp('/socios/7/foto')
  await userEvent.click(await screen.findByRole('button', { name: 'Quitar foto' }))

  expect(await screen.findByLabelText('Sacar foto')).toBeTruthy()
  expect(writes()).toEqual(['DELETE /api/members/7/photo'])
})

test('un archivo que no es una imagen muestra un aviso', async () => {
  renderApp('/socios/7/foto')
  await userEvent.upload(await screen.findByLabelText('Elegir de la galería'), new File(['x'], 'x.png', { type: 'image/png' }))
  fireEvent.error(screen.getByRole('dialog').querySelector('img')!)

  expect((await screen.findByRole('alert')).textContent).toContain('No se pudo abrir esa imagen')
  expect(screen.queryByRole('dialog')).toBeNull()
})

test('la ficha avisa si hay foto sin permiso registrado', async () => {
  member = { ...ana, photoConsent: null }
  renderApp('/socios/7')
  expect(await screen.findByText('Falta registrar el consentimiento de la foto.')).toBeTruthy()
})

test('al dar de baja se borra también la foto, salvo que se destilde', async () => {
  renderApp('/socios/7')
  await userEvent.click(await screen.findByRole('button', { name: 'Dar de baja' }))
  const checkbox = screen.getByRole<HTMLInputElement>('checkbox', { name: 'Borrar también su foto' })
  await userEvent.click(checkbox)
  expect(screen.getByText(/promete borrarla/)).toBeTruthy()
  await userEvent.click(checkbox)
  await userEvent.click(screen.getByRole('button', { name: 'Sí, dar de baja' }))

  await waitFor(() => expect(writes()).toEqual(['DELETE /api/members/7/photo', 'DELETE /api/members/7']))
})
