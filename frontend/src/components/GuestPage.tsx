import type { ReactNode } from 'react'
import { Logo } from './Logo'

/** Estructura de las páginas que se abren con un QR, sin login: el permiso de la foto y el alta de empleados. */
export function GuestPage({ children }: { children: ReactNode }) {
  return (
    <div className="min-h-dvh">
      <header className="border-b-4 border-brand-orange bg-brand-black px-4 py-3">
        <Logo className="text-2xl" />
      </header>
      <main className="mx-auto max-w-md px-4 py-6">{children}</main>
    </div>
  )
}

export function GuestMessage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section role="status" className="rounded-2xl bg-white p-6 text-center text-neutral-900">
      <h1 className="text-2xl font-bold">{title}</h1>
      <p className="mt-2 text-lg">{children}</p>
    </section>
  )
}
