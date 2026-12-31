import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { createDayPass, fetchDayPassPrice, type DayPass } from '../api/dayPasses'
import type { PaymentMethod } from '../api/fees'
import { BackLink } from '../components/BackLink'
import { Button } from '../components/Button'
import { PaymentError } from '../components/PaymentError'
import { PaymentMethodField } from '../components/PaymentMethodField'
import { TextField } from '../components/TextField'
import { formatAmount, formatMoney, parseMoney } from '../lib/format'

/** Cobrar un día suelto: solo la plata, sin preguntar quién es. */
export function DayPassPage() {
  const [registered, setRegistered] = useState<DayPass>()

  if (registered) return <DayPassRegistered dayPass={registered} onAnother={() => setRegistered(undefined)} />

  return (
    <>
      <BackLink to="/" />
      <h1 className="text-2xl font-bold">Cobrar un día suelto</h1>
      <p className="mt-1 mb-4 text-neutral-400">No hace falta que sea socio ni pedirle datos.</p>
      <DayPassForm onRegistered={setRegistered} />
    </>
  )
}

function DayPassForm({ onRegistered }: { onRegistered: (dayPass: DayPass) => void }) {
  const queryClient = useQueryClient()
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH')
  // null = el precio vigente. Solo guarda texto si el dueño lo cambia a mano.
  const [typedAmount, setTypedAmount] = useState<string | null>(null)
  const priceQuery = useQuery({
    queryKey: ['day-passes', 'price'],
    queryFn: ({ signal }) => fetchDayPassPrice(signal),
    staleTime: 0,
  })
  const amountText = typedAmount ?? (priceQuery.data ? formatAmount(priceQuery.data.amount) : '')
  const amount = parseMoney(amountText)
  const isAmountValid = amount !== null && amount > 0

  const mutation = useMutation({
    mutationFn: createDayPass,
    onSuccess: (dayPass) => {
      void queryClient.invalidateQueries({ queryKey: ['members', 'reports', 'cash'] })
      onRegistered(dayPass)
    },
  })

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault()
        if (isAmountValid) mutation.mutate({ paymentMethod, amount })
      }}
      className="space-y-5 rounded-2xl bg-white p-5 text-neutral-900"
    >
      <PaymentMethodField
        value={paymentMethod}
        onChange={(value) => {
          setPaymentMethod(value)
          mutation.reset()
        }}
      />
      <TextField
        label="Monto ($)"
        inputMode="decimal"
        autoComplete="off"
        value={amountText}
        error={typedAmount !== null && !isAmountValid ? 'Ingresá un monto válido, por ejemplo 10.000' : undefined}
        onChange={(event) => {
          setTypedAmount(event.target.value)
          mutation.reset()
        }}
      />
      {priceQuery.isError && typedAmount === null && (
        <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          {priceQuery.error.message} Podés escribir el monto a mano.
        </p>
      )}
      {mutation.isError && <PaymentError error={mutation.error} whereToCheck="la caja del mes en Reportes" />}
      <Button type="submit" disabled={!isAmountValid || mutation.isPending}>
        {mutation.isPending ? 'Registrando…' : 'Registrar'}
      </Button>
    </form>
  )
}

function DayPassRegistered({ dayPass, onAnother }: { dayPass: DayPass; onAnother: () => void }) {
  return (
    <section className="rounded-2xl bg-white p-6 text-center text-neutral-900">
      <p
        aria-hidden
        className="mx-auto flex size-16 items-center justify-center rounded-full bg-status-active text-3xl font-bold text-brand-black"
      >
        ✓
      </p>
      <h1 className="mt-4 text-2xl font-bold">Día registrado</h1>
      <p className="mt-2 text-lg">
        <strong>{formatMoney(dayPass.amount)}</strong> · {dayPass.paymentMethodLabel}
      </p>
      <div className="mt-6 space-y-3">
        <Link
          to="/"
          replace
          className="flex min-h-14 items-center justify-center rounded-xl bg-brand-orange text-lg font-bold text-brand-black"
        >
          Volver al inicio
        </Link>
        <button
          type="button"
          onClick={onAnother}
          className="min-h-12 w-full rounded-xl border-2 border-brand-black font-bold"
        >
          Cobrar otro día
        </button>
      </div>
    </section>
  )
}
