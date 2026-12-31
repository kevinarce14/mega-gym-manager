import { ApiError } from '../api/client'

type PaymentErrorProps = {
  error: Error
  /** Dónde se ve si el pago se guardó. */
  whereToCheck?: string
}

/** Error al registrar un pago. Si no se sabe si llegó a guardarse, avisa que se revise antes de repetirlo. */
export function PaymentError({ error, whereToCheck = 'el historial en la ficha' }: PaymentErrorProps) {
  // Sin respuesta o con un error del servidor, reintentar a ciegas podría cargar el pago dos veces.
  const isOutcomeUnknown = error instanceof ApiError && (error.status === 0 || error.status >= 500)

  return (
    <div role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
      <p>{error.message}</p>
      {isOutcomeUnknown && (
        <p className="mt-1 font-bold">
          Antes de reintentar, revisá {whereToCheck}: el pago pudo haberse registrado.
        </p>
      )}
    </div>
  )
}
