import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { createDayPassPrice, fetchDayPassPriceHistory } from '../api/dayPasses'
import { formatDate, formatMoney, parseMoney, todayIso } from '../lib/format'
import { Button } from './Button'
import { ErrorMessage } from './ErrorMessage'
import { FormStatus } from './FormStatus'
import { TextField } from './TextField'

/** Precio por día: uno solo para todos los medios de pago. */
export function DayPassPriceSettings() {
  const [amountText, setAmountText] = useState('')
  const [validFrom, setValidFrom] = useState(todayIso())
  const [errors, setErrors] = useState<{ amount?: string; validFrom?: string }>({})
  const queryClient = useQueryClient()
  const query = useQuery({
    queryKey: ['day-passes', 'prices'],
    queryFn: ({ signal }) => fetchDayPassPriceHistory(signal),
  })
  const mutation = useMutation({
    mutationFn: createDayPassPrice,
    onSuccess: () => {
      setAmountText('')
      void queryClient.invalidateQueries({ queryKey: ['day-passes'] })
    },
  })

  if (query.isPending) return <p className="text-neutral-400">Cargando precio por día…</p>
  if (query.isError) return <ErrorMessage error={query.error} onRetry={() => void query.refetch()} />

  // Vienen del más nuevo al más viejo: el primero que ya empezó a regir es el vigente.
  const today = todayIso()
  const current = query.data.find((price) => price.validFrom <= today)
  // Si se cargaron dos para el mismo día, vale el último cargado, que viene primero.
  const upcoming = query.data.filter(
    (price, index, all) =>
      price.validFrom > today && all.findIndex((other) => other.validFrom === price.validFrom) === index,
  )

  /** Al tocar cualquier campo se borra el resultado anterior. */
  function edit(change: () => void) {
    change()
    if (!mutation.isPending) mutation.reset()
  }

  return (
    <section aria-label="Precio por día" className="rounded-2xl bg-white p-5 text-neutral-900">
      <h2 className="text-lg font-bold">Precio por día</h2>
      <div className="flex items-baseline justify-between gap-3 py-3">
        <span>
          <span className="block font-medium">Todos los medios de pago</span>
          {current && <span className="text-sm text-neutral-600">Desde el {formatDate(current.validFrom)}</span>}
        </span>
        <span className="text-xl font-bold">{current ? formatMoney(current.amount) : 'Sin precio'}</span>
      </div>
      {upcoming.map((price) => (
        <p key={price.id} className="py-1 text-neutral-700">
          Próximo cambio: {formatMoney(price.amount)} desde el {formatDate(price.validFrom)}
        </p>
      ))}
      <form
        noValidate
        onSubmit={(event) => {
          event.preventDefault()
          const amount = parseMoney(amountText)
          const next = {
            amount: amount ? undefined : 'Ingresá el precio, por ejemplo 10.000',
            validFrom: validFrom >= todayIso() ? undefined : 'No puede ser una fecha pasada',
          }
          setErrors(next)
          if (amount && !next.validFrom) mutation.mutate({ amount, validFrom })
        }}
        className="mt-2 space-y-4 border-t border-neutral-200 pt-4"
      >
        <TextField
          label="Precio por día nuevo ($)"
          inputMode="decimal"
          autoComplete="off"
          value={amountText}
          error={errors.amount}
          onChange={(event) => edit(() => setAmountText(event.target.value))}
        />
        <TextField
          label="El precio por día rige desde"
          type="date"
          min={todayIso()}
          value={validFrom}
          error={errors.validFrom}
          onChange={(event) => edit(() => setValidFrom(event.target.value))}
        />
        <FormStatus
          error={mutation.error?.message}
          success={
            mutation.isSuccess &&
            `Por día: ${formatMoney(mutation.data.amount)} desde ${
              mutation.data.validFrom <= today ? 'hoy' : `el ${formatDate(mutation.data.validFrom)}`
            }.`
          }
        />
        <Button type="submit" disabled={mutation.isPending}>
          {mutation.isPending ? 'Guardando…' : 'Guardar precio por día'}
        </Button>
      </form>
    </section>
  )
}
