import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { createDrinkSale, fetchDrinks, type Drink, type DrinkSale } from '../api/drinks'
import type { PaymentMethod } from '../api/fees'
import { BackLink } from '../components/BackLink'
import { Button } from '../components/Button'
import { ChargeRegistered } from '../components/ChargeRegistered'
import { ErrorMessage } from '../components/ErrorMessage'
import { PaymentError } from '../components/PaymentError'
import { PaymentMethodField } from '../components/PaymentMethodField'
import { StepButton } from '../components/StepButton'
import { TextField } from '../components/TextField'
import { formatMoney, parseMoney } from '../lib/format'

// El mismo tope que DrinkSaleRequest en el backend.
const MAX_QUANTITY = 50

/** Vender una bebida: una de la lista corta u "Otra", con el monto a mano. */
export function DrinkPage() {
  const [registered, setRegistered] = useState<DrinkSale>()
  const query = useQuery({
    queryKey: ['drinks'],
    queryFn: ({ signal }) => fetchDrinks(signal),
    staleTime: 0,
  })

  if (registered) {
    const { drinkName, quantity, amount, paymentMethodLabel } = registered
    return (
      <ChargeRegistered
        title="Bebida registrada"
        amount={amount}
        detail={`${quantity > 1 ? `${quantity} × ` : ''}${drinkName} · ${paymentMethodLabel}`}
        anotherLabel="Vender otra bebida"
        onAnother={() => setRegistered(undefined)}
      />
    )
  }

  return (
    <>
      <BackLink to="/" />
      <h1 className="mb-4 text-2xl font-bold">Vender una bebida</h1>
      {query.isPending && <p className="text-neutral-400">Cargando bebidas…</p>}
      {query.isError && <ErrorMessage error={query.error} onRetry={() => void query.refetch()} />}
      {query.data && <DrinkForm drinks={query.data} onRegistered={setRegistered} />}
    </>
  )
}

type DrinkFormProps = {
  drinks: Drink[]
  onRegistered: (sale: DrinkSale) => void
}

function DrinkForm({ drinks, onRegistered }: DrinkFormProps) {
  const queryClient = useQueryClient()
  // Sin nada elegido al principio: una bebida ya marcada se cobraría por error.
  const [selected, setSelected] = useState<number | 'other'>()
  const [quantity, setQuantity] = useState(1)
  const [amountText, setAmountText] = useState('')
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH')

  const drink = drinks.find(({ id }) => id === selected)
  const typedAmount = parseMoney(amountText)
  const isTypedAmountValid = typedAmount !== null && typedAmount > 0
  const total = drink ? drink.price * quantity : selected === 'other' && isTypedAmountValid ? typedAmount : null

  const mutation = useMutation({
    mutationFn: createDrinkSale,
    onSuccess: (sale) => {
      void queryClient.invalidateQueries({ queryKey: ['members', 'reports', 'cash'] })
      onRegistered(sale)
    },
  })

  /** Al cambiar cualquier dato se borra el error anterior. */
  function edit(change: () => void) {
    change()
    mutation.reset()
  }

  function select(option: number | 'other') {
    edit(() => {
      setSelected(option)
      setQuantity(1)
    })
  }

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault()
        if (total === null) return
        mutation.mutate(drink ? { paymentMethod, drinkId: drink.id, quantity } : { paymentMethod, amount: total })
      }}
      className="space-y-5 rounded-2xl bg-white p-5 text-neutral-900"
    >
      <fieldset>
        <legend className="mb-2 font-medium">Bebida</legend>
        <div className="grid grid-cols-2 gap-2">
          {drinks.map(({ id, name, price }) => (
            <DrinkOption
              key={id}
              name={name}
              detail={formatMoney(price)}
              checked={selected === id}
              onSelect={() => select(id)}
            />
          ))}
          <DrinkOption
            name="Otra"
            detail="Escribir el monto"
            checked={selected === 'other'}
            onSelect={() => select('other')}
          />
        </div>
      </fieldset>

      {drink && (
        <div role="group" aria-label="Cantidad" className="flex items-center justify-between gap-4">
          <span className="font-medium">Cantidad</span>
          <div className="flex items-center gap-4">
            <StepButton
              label="Quitar una"
              symbol="−"
              disabled={quantity === 1}
              onClick={() => edit(() => setQuantity(quantity - 1))}
            />
            <output className="min-w-6 text-center text-2xl font-bold">{quantity}</output>
            <StepButton
              label="Agregar una"
              symbol="+"
              disabled={quantity === MAX_QUANTITY}
              onClick={() => edit(() => setQuantity(quantity + 1))}
            />
          </div>
        </div>
      )}
      {selected === 'other' && (
        <TextField
          label="Monto ($)"
          inputMode="decimal"
          autoComplete="off"
          autoFocus
          value={amountText}
          error={amountText && !isTypedAmountValid ? 'Ingresá un monto válido, por ejemplo 3.500' : undefined}
          onChange={(event) => edit(() => setAmountText(event.target.value))}
        />
      )}

      <PaymentMethodField value={paymentMethod} onChange={(value) => edit(() => setPaymentMethod(value))} />

      {mutation.isError && <PaymentError error={mutation.error} whereToCheck="la caja del mes en Reportes" />}
      <Button type="submit" disabled={total === null || mutation.isPending}>
        {mutation.isPending ? 'Registrando…' : total === null ? 'Registrar' : `Registrar ${formatMoney(total)}`}
      </Button>
    </form>
  )
}

type DrinkOptionProps = {
  name: string
  detail: string
  checked: boolean
  onSelect: () => void
}

function DrinkOption({ name, detail, checked, onSelect }: DrinkOptionProps) {
  return (
    <label className="flex min-h-16 min-w-0 cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-neutral-300 p-2 text-center has-checked:border-brand-orange has-checked:bg-brand-orange has-focus-visible:ring-2 has-focus-visible:ring-brand-black">
      <input type="radio" name="drink" className="sr-only" checked={checked} onChange={onSelect} />
      <span className="max-w-full font-bold break-words">{name}</span>
      <span className="text-sm">{detail}</span>
    </label>
  )
}
