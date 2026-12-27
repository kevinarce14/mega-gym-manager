import { cleanup, fireEvent, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { clearSession, saveSession } from '../auth/session'
import { renderApp } from '../test/renderApp'

// jsdom no dibuja imágenes: el recorte real se prueba en el navegador.
const cropped = new Blob(['recortada'], { type: 'image/jpeg' })
vi.mock('../lib/photoCrop', async (importOriginal) => ({
  ...(await importOriginal<object>()),
  renderCrop: async () => cropped,
}))

const ana = {
  id: 7,
  firstName: 'Ana',
  lastName: 'Gómez',
  phone: '5491130601712',
  dni: '30111222',
  hasPhoto: true,
  photoConsent: true,
  incomplete: false,
  billing: { status: 'UP_TO_DATE', statusLabel: 'Al día', dueDate: '2027-01-20', balance: 0 },
  birthDate: null,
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
    if (init?.method === 'DELETE') return new Response(null, { status: 204 })
    if (init?.method === 'POST' || init?.method === 'PUT') {
      const { photoConsent } = JSON.parse(init.body as string)
      member = { ...member, photoConsent, hasPhoto: member.hasPhoto && photoConsent }
      return Response.json(member)
    }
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

const consent = () => screen.getByRole('checkbox', { name: /aceptó que guardemos su foto/ })

async function choosePhoto(label: string) {
  await userEvent.upload(screen.getByLabelText(label), new File(['original'], 'cara.jpg', { type: 'image/jpeg' }))
  fireEvent.load(screen.getByRole('dialog').querySelector('img')!)
  await userEvent.click(screen.getByRole('button', { name: 'Usar esta foto' }))
}

async function fillNewMember() {
  member = { ...ana, hasPhoto: false }
  renderApp('/socios/nuevo')
  await userEvent.type(screen.getByLabelText('Nombre'), 'Ana')
  await userEvent.type(screen.getByLabelText('Apellido'), 'Gómez')
  await userEvent.type(screen.getByLabelText('DNI'), '30111222')
  await userEvent.type(screen.getByLabelText('Teléfono (WhatsApp)'), '1130601712')
  expect(screen.queryByLabelText('Sacar foto')).toBeNull() // sin consentimiento no se puede
  await userEvent.click(consent())
  expect(screen.getByLabelText('Sacar foto').getAttribute('capture')).toBe('environment') // abre la cámara
  document.documentElement.scrollTop = 500
  await choosePhoto('Sacar foto')
  expect(await screen.findByAltText('Foto elegida')).toBeTruthy()
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))
}

test('alta con foto: guarda el socio, después la foto recortada, y abre el pago', async () => {
  await fillNewMember()

  expect(await screen.findByRole('heading', { name: 'Registrar pago' })).toBeTruthy()
  expect(document.documentElement.scrollTop).toBe(0) // se ve primero la foto y el nombre
  expect(writes()).toEqual(['POST /api/members', 'PUT /api/members/7/photo'])
  const init = fetchMock.mock.calls.find(([url]) => String(url).endsWith('/photo'))?.[1]
  const form = init?.body as FormData
  const sent = form.get('file') as File
  expect([sent.type, sent.size]).toEqual([cropped.type, cropped.size])
  expect(new Headers(init?.headers).has('Content-Type')).toBe(false) // lo pone el navegador
})

test('si falla la foto, reintentar no registra al socio dos veces', async () => {
  rejectPhoto = true
  await fillNewMember()
  expect((await screen.findByRole('alert')).textContent).toContain('Los datos se guardaron, pero la foto no.')

  rejectPhoto = false
  await userEvent.click(screen.getByRole('button', { name: 'Registrar socio' }))

  expect(await screen.findByRole('heading', { name: 'Registrar pago' })).toBeTruthy()
  expect(writes()).toEqual([
    'POST /api/members',
    'PUT /api/members/7/photo',
    'PUT /api/members/7',
    'PUT /api/members/7/photo',
  ])
})

test('si falla la foto, se puede seguir sin ella', async () => {
  rejectPhoto = true
  await fillNewMember()

  await userEvent.click(await screen.findByRole('button', { name: 'Seguir sin la foto' }))

  expect(await screen.findByRole('heading', { name: 'Registrar pago' })).toBeTruthy()
})

test('al retirar el consentimiento avisa que se borra la foto', async () => {
  renderApp('/socios/7/editar')
  await screen.findByLabelText('Nombre')
  await userEvent.click(consent())
  expect(screen.getByText('al guardar se borra la foto')).toBeTruthy()

  await userEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }))

  expect(await screen.findByRole('heading', { name: 'Ana Gómez' })).toBeTruthy()
  expect(writes()).toEqual(['PUT /api/members/7']) // la borra el backend
})

test('quitar la foto la borra al guardar', async () => {
  renderApp('/socios/7/editar')
  await screen.findByLabelText('Nombre')
  await userEvent.click(screen.getByRole('button', { name: 'Quitar foto' }))
  expect(writes()).toEqual([])

  await userEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }))

  await waitFor(() => expect(writes()).toEqual(['PUT /api/members/7', 'DELETE /api/members/7/photo']))
})

test('un archivo que no es una imagen muestra un aviso', async () => {
  renderApp('/socios/7/editar')
  await screen.findByLabelText('Nombre')
  await userEvent.upload(screen.getByLabelText('Elegir de la galería'), new File(['x'], 'x.png', { type: 'image/png' }))
  fireEvent.error(screen.getByRole('dialog').querySelector('img')!)

  expect((await screen.findByRole('alert')).textContent).toContain('No se pudo abrir esa imagen')
  expect(screen.queryByRole('dialog')).toBeNull()
})

test('al dar de baja se puede borrar también la foto', async () => {
  renderApp('/socios/7')
  await userEvent.click(await screen.findByRole('button', { name: 'Dar de baja' }))
  await userEvent.click(screen.getByRole('checkbox', { name: 'Borrar también su foto' }))
  await userEvent.click(screen.getByRole('button', { name: 'Sí, dar de baja' }))

  await waitFor(() => expect(writes()).toEqual(['DELETE /api/members/7/photo', 'DELETE /api/members/7']))
})
