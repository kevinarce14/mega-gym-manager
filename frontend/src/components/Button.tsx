import type { ComponentProps } from 'react'

/** Botón principal. Texto negro sobre naranja: se lee mucho mejor que el blanco. */
export function Button({ className = '', type = 'button', ...props }: ComponentProps<'button'>) {
  return (
    <button
      type={type}
      className={`min-h-14 w-full rounded-xl bg-brand-orange px-4 text-lg font-bold text-brand-black transition hover:bg-brand-orange-dark active:scale-[0.98] disabled:opacity-60 ${className}`}
      {...props}
    />
  )
}
