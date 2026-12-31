import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { createDrink, deleteDrink, fetchDrinks, updateDrink, type Drink, type DrinkInput } from '../api/drinks'
import { formatAmount, formatMoney, parseMoney } from '../lib/format'
import { Button } from './Button'
import { ErrorMessage } from './ErrorMessage'
import { FormStatus } from './FormStatus'
import { TextField } from './TextField'

/** La lista de bebidas. Se edita de a una, en el mismo lugar donde está. */
export function DrinkSettings() {
  const [editing, setEditing] = useState<number | 'new'>()
  const query = useQuery({ queryKey: ['drinks'], queryFn: ({ signal }) => fetchDrinks(signal) })
  const close = () => setEditing(undefined)

  if (query.isPending) return <p className="text-neutral-400">Cargando bebidas…</p>
  if (query.isError) return <ErrorMessage error={query.error} onRetry={() => void query.refetch()} />

  return (
    <section aria-label="Bebidas" className="rounded-2xl bg-white p-5 text-neutral-900">
      <h2 className="text-lg font-bold">Bebidas</h2>
      <ul className="mt-2 divide-y divide-neutral-200">
        {query.data.map((drink) => (
          <li key={drink.id} className="py-3">
            {editing === drink.id ? (
              <DrinkEditor drink={drink} onClose={close} />
            ) : (
              <div className="flex items-center justify-between gap-3">
                <span className="min-w-0">
                  <span className="block font-medium break-words">{drink.name}</span>
                  <span className="font-bold">{formatMoney(drink.price)}</span>
                </span>
                <button
                  type="button"
                  aria-label={`Editar ${drink.name}`}
                  onClick={() => setEditing(drink.id)}
                  className="min-h-11 shrink-0 px-2 font-medium underline"
                >
                  Editar
                </button>
              </div>
            )}
          </li>
        ))}
      </ul>
      {editing === 'new' ? (
        <DrinkEditor onClose={close} />
      ) : (
        <button
          type="button"
          onClick={() => setEditing('new')}
          className="mt-3 min-h-12 w-full rounded-xl border-2 border-brand-black font-bold"
        >
          Agregar bebida
        </button>
      )}
    </section>
  )
}

/** Sin "drink", agrega una nueva. */
function DrinkEditor({ drink, onClose }: { drink?: Drink; onClose: () => void }) {
  const [name, setName] = useState(drink?.name ?? '')
  const [priceText, setPriceText] = useState(drink ? formatAmount(drink.price) : '')
  const [errors, setErrors] = useState<{ name?: string; price?: string }>({})
  const queryClient = useQueryClient()
  // Espera la lista nueva antes de cerrar, para que no se vea por un momento el dato viejo.
  const onSuccess = async () => {
    await queryClient.invalidateQueries({ queryKey: ['drinks'] })
    onClose()
  }
  const saveMutation = useMutation({
    mutationFn: (input: DrinkInput) => (drink ? updateDrink(drink.id, input) : createDrink(input)),
    onSuccess,
  })
  const deleteMutation = useMutation({ mutationFn: deleteDrink, onSuccess })
  const isPending = saveMutation.isPending || deleteMutation.isPending

  return (
    <form
      noValidate
      aria-label={drink ? `Editar ${drink.name}` : 'Agregar bebida'}
      onSubmit={(event) => {
        event.preventDefault()
        const price = parseMoney(priceText)
        const next = {
          name: name.trim() ? undefined : 'Ingresá el nombre',
          price: price ? undefined : 'Ingresá el precio, por ejemplo 3.500',
        }
        setErrors(next)
        deleteMutation.reset()
        if (price && !next.name) saveMutation.mutate({ name: name.trim(), price })
      }}
      className="space-y-4 py-2"
    >
      <TextField
        label="Nombre"
        autoComplete="off"
        maxLength={60}
        autoFocus={!drink}
        value={name}
        error={errors.name}
        onChange={(event) => setName(event.target.value)}
      />
      <TextField
        label="Precio ($)"
        inputMode="decimal"
        autoComplete="off"
        value={priceText}
        error={errors.price}
        onChange={(event) => setPriceText(event.target.value)}
      />
      <FormStatus error={(deleteMutation.error ?? saveMutation.error)?.message} />
      <Button type="submit" disabled={isPending}>
        {saveMutation.isPending ? 'Guardando…' : 'Guardar'}
      </Button>
      <div className="flex justify-between gap-3">
        <button type="button" onClick={onClose} disabled={isPending} className="min-h-11 font-medium underline">
          Cancelar
        </button>
        {drink && (
          <button
            type="button"
            onClick={() => {
              saveMutation.reset()
              deleteMutation.mutate(drink.id)
            }}
            disabled={isPending}
            className="min-h-11 font-medium text-status-expired underline"
          >
            Quitar de la lista
          </button>
        )}
      </div>
    </form>
  )
}
