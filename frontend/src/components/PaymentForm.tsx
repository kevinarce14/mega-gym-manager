import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { ApiError } from '../api/client'
import {
  createFees,
  fetchFeePreview,
  PAYMENT_METHODS,
  type Fee,
  type PaymentMethod,
} from '../api/fees'
import type { Member } from '../api/members'
import { formatAmount, formatDate, formatMoney, parseMoney, todayIso } from '../lib/format'
import { Button } from './Button'
import { TextField } from './TextField'

const MAX_MONTHS = 12

type PaymentFormProps = {
  member: Member
  onRegistered: (fees: Fee[]) => void
}

export function PaymentForm({ member, onRegistered }: PaymentFormProps) {
  const queryClient = useQueryClient()
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH')
  const [months, setMonths] = useState(1)
  const [paidAt, setPaidAt] = useState(todayIso)
  // null = el monto sugerido (el total). Solo guarda texto si el dueño lo cambia a mano.
  const [typedAmount, setTypedAmount] = useState<string | null>(null)

  const terms = { paymentMethod, months, paidAt }
  const isDateValid = paidAt !== '' && paidAt <= todayIso()

  // El backend calcula el precio y el vencimiento: las reglas de fechas están en un solo lugar.
  const previewQuery = useQuery({
    queryKey: ['fees', 'preview', member.id, terms],
    queryFn: ({ signal }) => fetchFeePreview(member.id, terms, signal),
    enabled: isDateValid,
    staleTime: 0,
    placeholderData: keepPreviousData,
  })
  // Mientras se recalcula, los números en pantalla son de la opción anterior: no se puede confirmar.
  const isUpToDate = isDateValid && previewQuery.isSuccess && !previewQuery.isPlaceholderData
  const preview = previewQuery.data

  const amountText = typedAmount ?? (preview ? formatAmount(preview.total) : '')
  const amount = parseMoney(amountText)
  const balance = preview && amount !== null ? preview.total - amount : 0
  const amountError = getAmountError()

  const mutation = useMutation({
    mutationFn: (input: { amount: number }) => createFees(member.id, { ...terms, ...input }),
    onSuccess: (fees) => {
      // Cambiaron el estado, el vencimiento y el saldo del socio.
      void queryClient.invalidateQueries({ queryKey: ['members'] })
      void queryClient.invalidateQueries({ queryKey: ['fees'] })
      onRegistered(fees)
    },
  })

  function getAmountError() {
    if (typedAmount === null || !isUpToDate || !preview) return undefined
    if (amount === null || amount <= 0) return 'Ingresá un monto válido, por ejemplo 55.000'
    if (amount > preview.total) return `Supera el total (${formatMoney(preview.total)})`
    return undefined
  }

  /** Cambiar el medio, los meses o la fecha cambia el total: se vuelve al monto sugerido. */
  function resetAmount() {
    setTypedAmount(null)
    mutation.reset()
  }

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault()
        if (isUpToDate && amount !== null && !amountError) mutation.mutate({ amount })
      }}
      className="space-y-5 rounded-2xl bg-white p-5 text-neutral-900"
    >
      <fieldset>
        <legend className="mb-2 font-medium">Medio de pago</legend>
        <div className="grid grid-cols-3 gap-2">
          {PAYMENT_METHODS.map(({ value, label }) => (
            <label
              key={value}
              className="flex min-h-14 cursor-pointer items-center justify-center rounded-xl border-2 border-neutral-300 px-1 text-center text-sm font-bold has-checked:border-brand-orange has-checked:bg-brand-orange has-focus-visible:ring-2 has-focus-visible:ring-brand-black"
            >
              <input
                type="radio"
                name="paymentMethod"
                className="sr-only"
                checked={paymentMethod === value}
                onChange={() => {
                  setPaymentMethod(value)
                  resetAmount()
                }}
              />
              {label}
            </label>
          ))}
        </div>
      </fieldset>

      <div role="group" aria-label="Cantidad de meses" className="flex items-center justify-between gap-4">
        <span className="font-medium">Meses</span>
        <div className="flex items-center gap-4">
          <StepButton
            label="Quitar un mes"
            symbol="−"
            disabled={months === 1}
            onClick={() => {
              setMonths(months - 1)
              resetAmount()
            }}
          />
          <output className="min-w-6 text-center text-2xl font-bold">{months}</output>
          <StepButton
            label="Agregar un mes"
            symbol="+"
            disabled={months === MAX_MONTHS}
            onClick={() => {
              setMonths(months + 1)
              resetAmount()
            }}
          />
        </div>
      </div>

      <TextField
        label="Fecha del pago"
        type="date"
        max={todayIso()}
        value={paidAt}
        error={isDateValid ? undefined : 'Elegí una fecha que no sea futura'}
        onChange={(event) => {
          setPaidAt(event.target.value)
          resetAmount()
        }}
      />

      <TextField
        label="Monto entregado ($)"
        inputMode="decimal"
        autoComplete="off"
        value={amountText}
        error={amountError}
        onChange={(event) => {
          setTypedAmount(event.target.value)
          mutation.reset()
        }}
      />

      {previewQuery.isError && (
        <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          {previewQuery.error.message}
        </p>
      )}

      {isDateValid && preview && !previewQuery.isError && (
        <div
          aria-live="polite"
          className={`rounded-xl bg-neutral-100 p-4 ${isUpToDate ? '' : 'opacity-50'}`}
        >
          <p>
            Total: <strong>{formatMoney(preview.total)}</strong>
          </p>
          <p>
            Cubre desde el {formatDate(preview.periodStart)}. Nuevo vencimiento:{' '}
            <strong>{formatDate(preview.periodEnd)}</strong>
          </p>
          {balance > 0 && !amountError && (
            <p className="mt-1 font-bold text-status-expired">Queda debiendo {formatMoney(balance)}</p>
          )}
        </div>
      )}

      {mutation.isError && (
        <div role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          <p>{mutation.error.message}</p>
          {isOutcomeUnknown(mutation.error) && (
            <p className="mt-1 font-bold">
              Antes de reintentar, revisá en la ficha si el vencimiento cambió: el pago pudo haberse registrado.
            </p>
          )}
        </div>
      )}

      <Button type="submit" disabled={!isUpToDate || mutation.isPending}>
        {mutation.isPending ? 'Registrando…' : 'Registrar pago'}
      </Button>
    </form>
  )
}

/** Sin respuesta o con un error del servidor, no se sabe si llegó a guardar: reintentar podría cobrar dos veces. */
function isOutcomeUnknown(error: Error) {
  return error instanceof ApiError && (error.status === 0 || error.status >= 500)
}

type StepButtonProps = {
  label: string
  symbol: string
  disabled: boolean
  onClick: () => void
}

function StepButton({ label, symbol, disabled, onClick }: StepButtonProps) {
  return (
    <button
      type="button"
      aria-label={label}
      disabled={disabled}
      onClick={onClick}
      className="size-12 rounded-full bg-brand-black text-2xl font-bold text-white disabled:opacity-30"
    >
      {symbol}
    </button>
  )
}
