import { useId, type ComponentProps } from 'react'

type TextFieldProps = ComponentProps<'input'> & {
  label: string
  error?: string
}

/** Campo de texto con etiqueta y mensaje de error, asociados para los lectores de pantalla. */
export function TextField({ label, error, className = '', ...props }: TextFieldProps) {
  const id = useId()
  const errorId = `${id}-error`

  return (
    <div>
      <label htmlFor={id} className="mb-1 block font-medium">
        {label}
      </label>
      {/* text-base (16px): con menos, iPhone hace zoom solo al tocar el campo. */}
      <input
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? errorId : undefined}
        className={`min-h-12 w-full rounded-xl border bg-white px-4 text-base text-neutral-900 outline-none focus:ring-2 focus:ring-brand-orange ${error ? 'border-status-expired' : 'border-neutral-300'} ${className}`}
        {...props}
      />
      {error && (
        <p id={errorId} className="mt-1 text-sm text-status-expired">
          {error}
        </p>
      )}
    </div>
  )
}
