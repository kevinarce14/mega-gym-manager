type FormStatusProps = {
  error?: string
  /** Mensaje de éxito. */
  success?: string | false
}

/** Resultado de guardar un formulario. Va junto al botón, donde está mirando quien acaba de tocarlo. */
export function FormStatus({ error, success }: FormStatusProps) {
  if (error) {
    return (
      <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
        {error}
      </p>
    )
  }
  if (!success) return null
  return (
    <p role="status" className="rounded-xl bg-green-100 p-3 font-medium text-green-900">
      ✓ {success}
    </p>
  )
}
