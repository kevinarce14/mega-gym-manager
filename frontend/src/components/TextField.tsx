import { useId, type ComponentProps, type ReactNode } from 'react'

type FieldProps = {
  label: string
  error?: string
}

/** Campo de texto con etiqueta y mensaje de error, asociados para los lectores de pantalla. */
export function TextField({ label, error, ...props }: ComponentProps<'input'> & FieldProps) {
  const id = useId()
  return (
    <FieldShell id={id} label={label} error={error}>
      <input {...controlProps(id, error)} {...props} />
    </FieldShell>
  )
}

/** Igual que TextField, pero de varios renglones. */
export function TextAreaField({ label, error, ...props }: ComponentProps<'textarea'> & FieldProps) {
  const id = useId()
  return (
    <FieldShell id={id} label={label} error={error}>
      <textarea {...controlProps(id, error)} {...props} />
    </FieldShell>
  )
}

function FieldShell({ id, label, error, children }: FieldProps & { id: string; children: ReactNode }) {
  return (
    <div>
      <label htmlFor={id} className="mb-1 block font-medium">
        {label}
      </label>
      {children}
      {error && (
        <p id={`${id}-error`} className="mt-1 text-sm text-status-expired">
          {error}
        </p>
      )}
    </div>
  )
}

function controlProps(id: string, error?: string) {
  return {
    id,
    'aria-invalid': error ? true : undefined,
    'aria-describedby': error ? `${id}-error` : undefined,
    // text-base (16px): con menos, iPhone hace zoom solo al tocar el campo.
    className: `min-h-12 w-full rounded-xl border bg-white px-4 py-2 text-base text-neutral-900 outline-none focus:ring-2 focus:ring-brand-orange ${error ? 'border-status-expired' : 'border-neutral-300'}`,
  }
}
