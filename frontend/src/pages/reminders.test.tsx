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
  billing: { status: 'DUE_SOON', statusLabel: 'Por vencer', dueDate: '2026-12-25', balance: 15000 },
  joinedAt: '2026-11-01',
}

const due = {
  member: ana,
  type: 'DUE',
  typeLabel: 'Vence hoy',
  message: '¡Hola Ana! Hoy vence tu cuota.',
  link: 'https://wa.me/5491130601712?text=Hoy',
}
const balance = { ...due, type: 'BALANCE', message: '¡Hola Ana! Debés $15.000.', link: 'https://wa.me/5491130601712?text=Saldo' }

const members = { upToDate: 0, dueSoon: 1, overdue: 0, inactive: 0, withDebt: 1, incomplete: 0 }

const fetchMock = vi.fn<typeof fetch>()
/** Tipos ya enviados: el "backend" de estos tests los devuelve con la fecha en sentOn. */
let sent: string[]
let rejectSend: boolean

const withSent = (reminder: typeof due) => ({ ...reminder, sentOn: sent.includes(reminder.type) ? '2026-12-25' : null })

beforeEach(() => {
  sent = []
  rejectSend = false
  vi.stubGlobal('fetch', fetchMock)
  fetchMock.mockReset()
  fetchMock.mockImplementation(async (input, init) => {
    const url = String(input)
    if (init?.method === 'POST') {
      if (rejectSend) return Response.json({ detail: 'Cambió la situación del socio.' }, { status: 400 })
      const { type } = JSON.parse(init.body as string)
      sent.push(type)
      return Response.json(withSent(type === 'DUE' ? due : balance), { status: 201 })
    }
    if (init?.method === 'DELETE') {
      sent = sent.filter((type) => !url.endsWith(`/api/members/7/reminders/${type}`))
      return new Response(null, { status: 204 })
    }
    if (url.endsWith('/api/dashboard')) return Response.json({ members, reminders: [withSent(due)] })
    if (url.endsWith('/reminders')) return Response.json([withSent(due), withSent(balance)])
    return Response.json(url.endsWith('/fees') ? [] : ana)
  })
  clearSession()
  saveSession({
    accessToken: 'token',
    expiresAt: new Date(Date.now() + 3_600_000).toISOString(),
    username: 'admin',
  })
})

afterEach(cleanup)

const posts = () =>
  fetchMock.mock.calls
    .filter(([, init]) => init?.method === 'POST')
    .map(([url, init]) => [String(url), JSON.parse(init?.body as string)])

test('desde el panel abre WhatsApp, registra el envío y queda marcado', async () => {
  renderApp('/')

  const link = await screen.findByRole<HTMLAnchorElement>('link', {
    name: 'Enviar recordatorio a Ana Gómez por WhatsApp',
  })
  expect(link.href).toBe(due.link)
  expect(link.target).toBe('_blank')
  expect(screen.getByText('Falta enviar 1.')).toBeTruthy()
  await userEvent.click(link)

  expect(await screen.findByText(/✓ Recordatorio del día del vencimiento ya enviado/)).toBeTruthy()
  expect(screen.queryByRole('link', { name: /por WhatsApp$/ })).toBeNull() // no se puede repetir
  expect(await screen.findByText('Ya enviaste todos los de hoy.')).toBeTruthy()
  expect(posts()).toEqual([['/api/reminders', { memberId: 7, type: 'DUE' }]])
})

test('sin avisos pendientes, el panel lo dice', async () => {
  fetchMock.mockImplementation(async () => Response.json({ members, reminders: [] }))
  renderApp('/')

  expect(await screen.findByText('No hay avisos para mandar hoy.')).toBeTruthy()
})

test('la ficha muestra cada mensaje, y mandar el del saldo no marca el del vencimiento', async () => {
  renderApp('/socios/7')

  expect(await screen.findByText(due.message)).toBeTruthy()
  expect(screen.getByText(balance.message)).toBeTruthy()
  await userEvent.click(screen.getByRole('link', { name: /^Recordar saldo a Ana/ }))

  await waitFor(() => expect(screen.getAllByText('✓ Recordatorio enviado hoy')).toHaveLength(1))
  expect(screen.getByRole('link', { name: /^Enviar recordatorio a Ana/ })).toBeTruthy()
  expect(screen.getByRole('link', { name: /^Enviar de nuevo a Ana/ })).toBeTruthy() // el de saldo se puede repetir
  expect(posts()).toEqual([['/api/reminders', { memberId: 7, type: 'BALANCE' }]])
})

test('si no se pudo registrar, avisa y no lo marca como enviado', async () => {
  rejectSend = true
  renderApp('/')

  await userEvent.click(await screen.findByRole('link', { name: /^Enviar recordatorio a Ana/ }))

  expect((await screen.findByRole('alert')).textContent).toContain('El envío no quedó registrado')
  expect(screen.queryByText(/ya enviado/)).toBeNull()
})

test('si no lo envió, lo deshace y puede mandarlo', async () => {
  sent = ['DUE']
  renderApp('/')

  await userEvent.click(await screen.findByRole('button', { name: /^No lo envié/ }))

  expect(await screen.findByRole('link', { name: /^Enviar recordatorio a Ana/ })).toBeTruthy()
  expect(screen.queryByText(/ya enviado/)).toBeNull()
  expect(await screen.findByText('Falta enviar 1.')).toBeTruthy()
})

test('después de enviarlo y deshacerlo no queda marcado', async () => {
  renderApp('/')

  await userEvent.click(await screen.findByRole('link', { name: /^Enviar recordatorio a Ana/ }))
  await userEvent.click(await screen.findByRole('button', { name: /^No lo envié/ }))

  expect(await screen.findByRole('link', { name: /^Enviar recordatorio a Ana/ })).toBeTruthy()
  expect(screen.queryByText(/ya enviado/)).toBeNull()
})
