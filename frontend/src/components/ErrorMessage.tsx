type ErrorMessageProps = {
  error: Error
  onRetry: () => void
}

/** Aviso cuando falla la carga de datos, con botón para volver a intentar. */
export function ErrorMessage({ error, onRetry }: ErrorMessageProps) {
  return (
    <div role="alert" className="rounded-xl bg-red-100 p-4 text-red-800">
      <p>{error.message}</p>
      <button type="button" onClick={onRetry} className="mt-2 min-h-11 font-bold underline">
        Reintentar
      </button>
    </div>
  )
}
