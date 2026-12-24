import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { voidPayment, type Payment } from '../api/fees'
import { formatDate, formatMoney } from '../lib/format'
import { useInvalidateBilling } from '../lib/useFees'
import { TextField } from './TextField'

/** Botón "Anular" de un pago cargado por error. Pide el motivo, que queda en el historial. */
export function VoidPayment({ payment }: { payment: Payment }) {
  const [isOpen, setIsOpen] = useState(false)
  const [reason, setReason] = useState('')
  const [isReasonMissing, setIsReasonMissing] = useState(false)
  const invalidateBilling = useInvalidateBilling()
  const mutation = useMutation({
    mutationFn: (text: string) => voidPayment(payment.id, text),
    onSuccess: invalidateBilling,
  })

  if (!isOpen) {
    return (
      <button
        type="button"
        aria-label={`Anular el pago de ${formatMoney(payment.amount)} del ${formatDate(payment.paidAt)}`}
        onClick={() => setIsOpen(true)}
        className="min-h-11 text-sm font-medium text-neutral-600 underline"
      >
        Anular
      </button>
    )
  }

  return (
    <form
      noValidate
      onSubmit={(event) => {
        event.preventDefault()
        const text = reason.trim()
        setIsReasonMissing(!text)
        if (text) mutation.mutate(text)
      }}
      className="mt-2 space-y-3 border-t border-neutral-300 pt-3"
    >
      <p>Deja de contar como cobrado, y el vencimiento o el saldo del socio se recalculan.</p>
      <TextField
        label="Motivo de la anulación"
        placeholder="Por ejemplo: me equivoqué de socio"
        autoFocus
        autoComplete="off"
        maxLength={255}
        value={reason}
        error={isReasonMissing ? 'Indicá el motivo' : undefined}
        onChange={(event) => setReason(event.target.value)}
      />
      {mutation.isError && (
        <p role="alert" className="rounded-xl bg-red-100 p-3 text-red-800">
          {mutation.error.message}
        </p>
      )}
      <div className="flex gap-3">
        <button
          type="button"
          onClick={() => {
            setIsOpen(false)
            setIsReasonMissing(false)
            mutation.reset()
          }}
          disabled={mutation.isPending}
          className="min-h-12 flex-1 rounded-xl border border-neutral-400 font-bold"
        >
          Cancelar
        </button>
        <button
          type="submit"
          disabled={mutation.isPending || mutation.isSuccess}
          className="min-h-12 flex-1 rounded-xl bg-status-expired font-bold text-white disabled:opacity-60"
        >
          {mutation.isPending ? 'Anulando…' : 'Anular pago'}
        </button>
      </div>
    </form>
  )
}
