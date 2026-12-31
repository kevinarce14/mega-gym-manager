import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { PAYMENT_METHODS, type PaymentMethod } from '../api/fees'
import { createPrice, fetchPriceHistory, type Price } from '../api/prices'
import { formatDate, formatMoney, parseMoney, todayIso } from '../lib/format'
import { Button } from './Button'
import { DayPassPriceSettings } from './DayPassPriceSettings'
import { ErrorMessage } from './ErrorMessage'
import { FormStatus } from './FormStatus'
import { PaymentMethodField } from './PaymentMethodField'
import { TextField } from './TextField'

/** Precios de la cuota (vigentes, programados y carga de uno nuevo) y, al final, el precio por día. */
export function PriceSettings() {
  const query = useQuery({
    queryKey: ['prices', 'history'],
    queryFn: ({ signal }) => fetchPriceHistory(signal),
  })

  if (query.isPending) return <p className="text-neutral-400">Cargando precios…</p>
  if (query.isError) return <ErrorMessage error={query.error} onRetry={() => void query.refetch()} />

  // Vienen del más nuevo al más viejo: el primero que ya empezó a regir es el vigente.
  const today = todayIso()
  const current = PAYMENT_METHODS.map(({ value, label }) => ({
    label,
    price: query.data.find((price) => price.paymentMethod === value && price.validFrom <= today),
  }))
  // Si se cargaron dos para el mismo día y medio, vale el último cargado, que viene primero.
  const upcoming = query.data.filter(
    (price, index, all) =>
      price.validFrom > today &&
      all.findIndex((o) => o.paymentMethod === price.paymentMethod && o.validFrom === price.validFrom) === index,
  )

  return (
    <div className="space-y-4">
      <section aria-label="Precios vigentes" className="rounded-2xl bg-white p-5 text-neutral-900">
        <h2 className="text-lg font-bold">Precio de la cuota</h2>
        <ul className="mt-2 divide-y divide-neutral-200">
          {current.map(({ label, price }) => (
            <li key={label} className="flex items-baseline justify-between gap-3 py-3">
              <span>
                <span className="block font-medium">{label}</span>
                {price && <span className="text-sm text-neutral-600">Desde el {formatDate(price.validFrom)}</span>}
              </span>
              <span className="text-xl font-bold">{price ? formatMoney(price.amount) : 'Sin precio'}</span>
            </li>
          ))}
        </ul>
        {upcoming.length > 0 && (
          <>
            <h3 className="mt-3 font-bold">Próximos cambios</h3>
            <ul>
              {upcoming.map((price) => (
                <li key={price.id} className="py-1 text-neutral-700">
                  {price.paymentMethodLabel}: {formatMoney(price.amount)} desde el {formatDate(price.validFrom)}
                </li>
              ))}
            </ul>
          </>
        )}
      </section>
      <PriceForm />
      <DayPassPriceSettings />
    </div>
  )
}

function savedText({ paymentMethodLabel, amount, validFrom }: Price) {
  const when = validFrom <= todayIso() ? 'desde hoy' : `desde el ${formatDate(validFrom)}`
  return `${paymentMethodLabel}: ${formatMoney(amount)} ${when}.`
}

function PriceForm() {
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH')
  const [amountText, setAmountText] = useState('')
  const [validFrom, setValidFrom] = useState(todayIso())
  const [errors, setErrors] = useState<{ amount?: string; validFrom?: string }>({})
  const queryClient = useQueryClient()
  const mutation = useMutation({
    mutationFn: createPrice,
    onSuccess: () => {
      setAmountText('')
      void queryClient.invalidateQueries({ queryKey: ['prices'] })
      void queryClient.invalidateQueries({ queryKey: ['fees'] }) // el monto sugerido al registrar un pago
    },
  })

  /** Al tocar cualquier campo se borra el resultado anterior. */
  function edit(change: () => void) {
    change()
    if (!mutation.isPending) mutation.reset()
  }

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault()
        const amount = parseMoney(amountText)
        const next = {
          amount: amount ? undefined : 'Ingresá el precio, por ejemplo 60.000',
          validFrom: validFrom >= todayIso() ? undefined : 'No puede ser una fecha pasada',
        }
        setErrors(next)
        if (amount && !next.validFrom) mutation.mutate({ paymentMethod, amount, validFrom })
      }}
      className="space-y-4 rounded-2xl bg-white p-5 text-neutral-900"
    >
      <h2 className="text-lg font-bold">Cambiar el precio de la cuota</h2>
      <PaymentMethodField value={paymentMethod} onChange={(value) => edit(() => setPaymentMethod(value))} />
      <TextField
        label="Precio nuevo ($)"
        inputMode="decimal"
        autoComplete="off"
        value={amountText}
        error={errors.amount}
        onChange={(event) => edit(() => setAmountText(event.target.value))}
      />
      <TextField
        label="Rige desde"
        type="date"
        min={todayIso()}
        value={validFrom}
        error={errors.validFrom}
        onChange={(event) => edit(() => setValidFrom(event.target.value))}
      />
      <p className="text-sm text-neutral-600">Las cuotas ya registradas no cambian.</p>
      <FormStatus error={mutation.error?.message} success={mutation.isSuccess && savedText(mutation.data)} />
      <Button type="submit" disabled={mutation.isPending}>
        {mutation.isPending ? 'Guardando…' : 'Guardar precio'}
      </Button>
    </form>
  )
}
